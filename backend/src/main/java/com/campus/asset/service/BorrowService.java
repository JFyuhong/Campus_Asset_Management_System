package com.campus.asset.service;

import com.campus.asset.dto.BorrowApplyRequest;
import com.campus.asset.dto.BorrowApprovalRequest;
import com.campus.asset.dto.RepairOrderRequest;
import com.campus.asset.dto.ReturnCheckRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.AssetEventRepository;
import com.campus.asset.repository.AssetRepository;
import com.campus.asset.repository.BorrowRepository;
import com.campus.asset.repository.NotificationRepository;
import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.repository.RepairRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.MapValues;
import com.campus.asset.util.RoleGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
public class BorrowService {
    private final BorrowRepository borrowRepository;
    private final AssetRepository assetRepository;
    private final RepairRepository repairRepository;
    private final OperationLogRepository logRepository;
    private final AssetEventRepository eventRepository;
    private final NotificationRepository notificationRepository;

    public BorrowService(BorrowRepository borrowRepository,
                         AssetRepository assetRepository,
                         RepairRepository repairRepository,
                         OperationLogRepository logRepository,
                         AssetEventRepository eventRepository,
                         NotificationRepository notificationRepository) {
        this.borrowRepository = borrowRepository;
        this.assetRepository = assetRepository;
        this.repairRepository = repairRepository;
        this.logRepository = logRepository;
        this.eventRepository = eventRepository;
        this.notificationRepository = notificationRepository;
    }

    public List<Map<String, Object>> applications(Map<String, Object> currentUser) {
        boolean onlyMine = RoleGuard.isAny(currentUser, "USER");
        return borrowRepository.applications(CurrentUser.id(currentUser), onlyMine);
    }

    public List<Map<String, Object>> records(Map<String, Object> currentUser) {
        boolean onlyMine = RoleGuard.isAny(currentUser, "USER");
        List<Map<String, Object>> rows = borrowRepository.records(CurrentUser.id(currentUser), onlyMine);
        rows.forEach(this::markRuntimeOverdue);
        return rows;
    }

    @Transactional
    public Long apply(BorrowApplyRequest request, Map<String, Object> currentUser) {
        if (request.startDate() == null || request.expectedReturnDate() == null) {
            throw new BusinessException("借用日期不能为空");
        }
        if (!request.expectedReturnDate().isAfter(request.startDate())) {
            throw new BusinessException("预计归还日期必须晚于借用开始日期");
        }
        Map<String, Object> asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new BusinessException("资产不存在"));
        if (!"AVAILABLE".equals(MapValues.string(asset, "status"))) {
            throw new BusinessException("只有可借用状态的资产可以提交申请");
        }
        Long applicationId = borrowRepository.createApplication(request, CurrentUser.id(currentUser));
        assetRepository.updateStatus(request.assetId(), "PENDING");
        eventRepository.add(request.assetId(), CurrentUser.id(currentUser), "BORROW_APPLY",
                MapValues.string(asset, "status"), "PENDING", "提交借用申请：" + request.reason());
        notificationRepository.addForRoles("有新的借用申请待审批",
                MapValues.string(asset, "assetName") + " 正在等待审批。",
                "APPROVAL", "BORROW_APPLICATION", applicationId, "ADMIN", "ASSET_MANAGER");
        logRepository.add(CurrentUser.id(currentUser), "借用申请", "提交申请", applicationId, MapValues.string(asset, "assetName"));
        return applicationId;
    }

    @Transactional
    public void approve(Long id, BorrowApprovalRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        Map<String, Object> application = borrowRepository.findApplication(id)
                .orElseThrow(() -> new BusinessException("借用申请不存在"));
        if (!"PENDING".equals(MapValues.string(application, "status"))) {
            throw new BusinessException("只有待审批申请可以处理");
        }
        Long assetId = MapValues.number(application, "assetId");
        Map<String, Object> asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new BusinessException("资产不存在"));
        String action = request.action().toUpperCase();
        if ("APPROVE".equals(action)) {
            if (!List.of("PENDING", "AVAILABLE").contains(MapValues.string(asset, "status"))) {
                throw new BusinessException("资产当前状态不允许审批通过");
            }
            borrowRepository.approveApplication(id, CurrentUser.id(currentUser), "APPROVED", request.comment());
            borrowRepository.createRecord(
                    id,
                    assetId,
                    MapValues.number(application, "applicantId"),
                    MapValues.date(application, "startDate"),
                    MapValues.date(application, "expectedReturnDate"));
            assetRepository.markBorrowed(assetId);
            assetRepository.updateHealthScore(assetId, assetRepository.calculateRiskAwareHealth(assetId));
            eventRepository.add(assetId, CurrentUser.id(currentUser), "BORROW_APPROVE",
                    MapValues.string(asset, "status"), "BORROWED", "审批通过：" + request.comment());
            notificationRepository.add(MapValues.number(application, "applicantId"),
                    "借用申请已通过",
                    MapValues.string(asset, "assetName") + " 的借用申请已通过。",
                    "APPROVAL", "BORROW_APPLICATION", id);
            logRepository.add(CurrentUser.id(currentUser), "借用审批", "审批通过", id, MapValues.string(asset, "assetName"));
            return;
        }
        if ("REJECT".equals(action)) {
            if (request.comment() == null || request.comment().isBlank()) {
                throw new BusinessException("驳回时需要填写原因");
            }
            borrowRepository.approveApplication(id, CurrentUser.id(currentUser), "REJECTED", request.comment());
            assetRepository.updateStatus(assetId, "AVAILABLE");
            eventRepository.add(assetId, CurrentUser.id(currentUser), "BORROW_REJECT",
                    MapValues.string(asset, "status"), "AVAILABLE", "审批驳回：" + request.comment());
            notificationRepository.add(MapValues.number(application, "applicantId"),
                    "借用申请被驳回",
                    MapValues.string(asset, "assetName") + " 的借用申请被驳回：" + request.comment(),
                    "APPROVAL", "BORROW_APPLICATION", id);
            logRepository.add(CurrentUser.id(currentUser), "借用审批", "审批驳回", id, request.comment());
            return;
        }
        throw new BusinessException("审批动作不合法");
    }

    @Transactional
    public void cancel(Long id, Map<String, Object> currentUser) {
        Map<String, Object> application = borrowRepository.findApplication(id)
                .orElseThrow(() -> new BusinessException("借用申请不存在"));
        if (!"PENDING".equals(MapValues.string(application, "status"))) {
            throw new BusinessException("只有待审批申请可以取消");
        }
        boolean owner = CurrentUser.id(currentUser).equals(MapValues.number(application, "applicantId"));
        if (!owner && !RoleGuard.isAny(currentUser, "ADMIN", "ASSET_MANAGER")) {
            throw new BusinessException(403, "只能取消自己的待审批申请");
        }
        borrowRepository.approveApplication(id, CurrentUser.id(currentUser), "CANCELLED", "申请人取消");
        assetRepository.updateStatus(MapValues.number(application, "assetId"), "AVAILABLE");
        eventRepository.add(MapValues.number(application, "assetId"), CurrentUser.id(currentUser), "BORROW_CANCEL",
                "PENDING", "AVAILABLE", "取消借用申请");
        logRepository.add(CurrentUser.id(currentUser), "借用申请", "取消申请", id, null);
    }

    @Transactional
    public void requestReturn(Long recordId, Map<String, Object> currentUser) {
        Map<String, Object> record = borrowRepository.findRecord(recordId)
                .orElseThrow(() -> new BusinessException("借用记录不存在"));
        if (!"BORROWING".equals(MapValues.string(record, "returnStatus"))) {
            throw new BusinessException("只有借用中的记录可以申请归还");
        }
        boolean owner = CurrentUser.id(currentUser).equals(MapValues.number(record, "borrowerId"));
        if (!owner && !RoleGuard.isAny(currentUser, "ADMIN", "ASSET_MANAGER")) {
            throw new BusinessException(403, "只能申请归还自己的借用记录");
        }
        borrowRepository.requestReturn(recordId);
        Long assetId = MapValues.number(record, "assetId");
        Map<String, Object> asset = assetRepository.findById(assetId).orElseThrow(() -> new BusinessException("资产不存在"));
        eventRepository.add(assetId, CurrentUser.id(currentUser), "RETURN_REQUEST",
                "BORROWED", "BORROWED", "借用人申请归还，等待管理员验收");
        notificationRepository.addForRoles("有资产待归还验收",
                MapValues.string(asset, "assetName") + " 已申请归还，请进行验收。",
                "RETURN", "BORROW_RECORD", recordId, "ADMIN", "ASSET_MANAGER");
        logRepository.add(CurrentUser.id(currentUser), "归还申请", "申请归还", recordId, MapValues.string(asset, "assetName"));
    }

    @Transactional
    public void returnCheck(Long recordId, ReturnCheckRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        Map<String, Object> record = borrowRepository.findRecord(recordId)
                .orElseThrow(() -> new BusinessException("借用记录不存在"));
        if (!List.of("BORROWING", "RETURN_REQUESTED").contains(MapValues.string(record, "returnStatus"))) {
            throw new BusinessException("该记录已经完成归还");
        }
        String checkResult = request.checkResult().toUpperCase();
        if (!List.of("GOOD", "DAMAGED").contains(checkResult)) {
            throw new BusinessException("验收结果不合法");
        }
        if ("DAMAGED".equals(checkResult) && (request.damageDescription() == null || request.damageDescription().isBlank())) {
            throw new BusinessException("资产损坏时必须填写损坏说明");
        }

        LocalDate today = LocalDate.now();
        LocalDate expectedReturnDate = MapValues.date(record, "expectedReturnDate");
        int overdueDays = today.isAfter(expectedReturnDate) ? (int) ChronoUnit.DAYS.between(expectedReturnDate, today) : 0;
        Long assetId = MapValues.number(record, "assetId");
        borrowRepository.completeRecord(recordId, today, overdueDays, checkResult, request.damageDescription());
        if ("DAMAGED".equals(checkResult)) {
            assetRepository.markRepairing(assetId);
            Long repairId = repairRepository.create(new RepairOrderRequest(
                    assetId,
                    null,
                    "RETURN_CHECK",
                    "归还验收发现损坏：" + request.damageDescription(),
                    BigDecimal.ZERO), CurrentUser.id(currentUser));
            assetRepository.updateHealthScore(assetId, assetRepository.calculateRiskAwareHealth(assetId));
            eventRepository.add(assetId, CurrentUser.id(currentUser), "RETURN_DAMAGED",
                    "BORROWED", "REPAIRING", "归还验收损坏，自动生成维修工单");
            notificationRepository.add(MapValues.number(record, "borrowerId"),
                    "归还验收完成：资产损坏",
                    "归还资产验收为损坏，系统已生成维修工单。",
                    "RETURN", "BORROW_RECORD", recordId);
            notificationRepository.addForRoles("自动生成维修工单",
                    "归还验收发现损坏，已生成维修工单 #" + repairId,
                    "REPAIR", "REPAIR_ORDER", repairId, "ADMIN", "ASSET_MANAGER");
        } else {
            assetRepository.updateStatus(assetId, "AVAILABLE");
            assetRepository.updateHealthScore(assetId, assetRepository.calculateRiskAwareHealth(assetId));
            eventRepository.add(assetId, CurrentUser.id(currentUser), "RETURN_GOOD",
                    "BORROWED", "AVAILABLE", "归还验收完好");
            notificationRepository.add(MapValues.number(record, "borrowerId"),
                    "归还验收完成",
                    "资产已归还并验收完好。",
                    "RETURN", "BORROW_RECORD", recordId);
        }
        logRepository.add(CurrentUser.id(currentUser), "归还验收", "确认归还", recordId, checkResult);
    }

    private void markRuntimeOverdue(Map<String, Object> row) {
        if (!List.of("BORROWING", "RETURN_REQUESTED").contains(MapValues.string(row, "returnStatus"))) {
            return;
        }
        LocalDate expected = MapValues.date(row, "expectedReturnDate");
        if (expected != null && LocalDate.now().isAfter(expected)) {
            row.put("runtimeOverdue", true);
            row.put("runtimeOverdueDays", (int) ChronoUnit.DAYS.between(expected, LocalDate.now()));
        }
    }
}
