package com.campus.asset.service;

import com.campus.asset.dto.ScrapApprovalRequest;
import com.campus.asset.dto.ScrapRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.AssetEventRepository;
import com.campus.asset.repository.AssetRepository;
import com.campus.asset.repository.NotificationRepository;
import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.repository.ScrapRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.MapValues;
import com.campus.asset.util.RoleGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ScrapService {
    private final ScrapRepository scrapRepository;
    private final AssetRepository assetRepository;
    private final OperationLogRepository logRepository;
    private final AssetEventRepository eventRepository;
    private final NotificationRepository notificationRepository;

    public ScrapService(ScrapRepository scrapRepository,
                        AssetRepository assetRepository,
                        OperationLogRepository logRepository,
                        AssetEventRepository eventRepository,
                        NotificationRepository notificationRepository) {
        this.scrapRepository = scrapRepository;
        this.assetRepository = assetRepository;
        this.logRepository = logRepository;
        this.eventRepository = eventRepository;
        this.notificationRepository = notificationRepository;
    }

    public List<Map<String, Object>> list(Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        return scrapRepository.findAll();
    }

    @Transactional
    public Long create(ScrapRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        Map<String, Object> asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new BusinessException("资产不存在"));
        String status = MapValues.string(asset, "status");
        if ("BORROWED".equals(status) || "PENDING".equals(status)) {
            throw new BusinessException("借用中或审批中的资产不能直接报废");
        }
        if ("SCRAPPED".equals(status)) {
            throw new BusinessException("资产已经报废");
        }
        Long id = scrapRepository.create(request, CurrentUser.id(currentUser));
        eventRepository.add(request.assetId(), CurrentUser.id(currentUser), "SCRAP_REQUEST",
                status, status, "提交报废申请：" + request.reason());
        notificationRepository.addForRoles("有新的报废申请待审批",
                MapValues.string(asset, "assetName") + " 提交了报废申请。",
                "SCRAP", "SCRAP_RECORD", id, "ADMIN", "ASSET_MANAGER");
        logRepository.add(CurrentUser.id(currentUser), "报废管理", "提交报废", id, MapValues.string(asset, "assetName"));
        return id;
    }

    @Transactional
    public void approve(Long id, ScrapApprovalRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        Map<String, Object> record = scrapRepository.findById(id)
                .orElseThrow(() -> new BusinessException("报废记录不存在"));
        if (!"PENDING".equals(MapValues.string(record, "status"))) {
            throw new BusinessException("只有待审批报废记录可以处理");
        }
        String action = request.action().toUpperCase();
        if ("APPROVE".equals(action)) {
            Map<String, Object> asset = assetRepository.findById(MapValues.number(record, "assetId"))
                    .orElseThrow(() -> new BusinessException("资产不存在"));
            scrapRepository.approve(id, CurrentUser.id(currentUser), "APPROVED", request.comment());
            assetRepository.updateStatus(MapValues.number(record, "assetId"), "SCRAPPED");
            assetRepository.updateHealthScore(MapValues.number(record, "assetId"), assetRepository.calculateRiskAwareHealth(MapValues.number(record, "assetId")));
            eventRepository.add(MapValues.number(record, "assetId"), CurrentUser.id(currentUser), "SCRAP_APPROVE",
                    MapValues.string(asset, "status"), "SCRAPPED", "报废审批通过：" + request.comment());
            notificationRepository.add(MapValues.number(record, "applicantId"),
                    "报废申请已通过", "报废审批通过：" + request.comment(),
                    "SCRAP", "SCRAP_RECORD", id);
            logRepository.add(CurrentUser.id(currentUser), "报废管理", "审批通过", id, request.comment());
            return;
        }
        if ("REJECT".equals(action)) {
            if (request.comment() == null || request.comment().isBlank()) {
                throw new BusinessException("驳回时需要填写原因");
            }
            scrapRepository.approve(id, CurrentUser.id(currentUser), "REJECTED", request.comment());
            notificationRepository.add(MapValues.number(record, "applicantId"),
                    "报废申请被驳回", "报废审批驳回：" + request.comment(),
                    "SCRAP", "SCRAP_RECORD", id);
            logRepository.add(CurrentUser.id(currentUser), "报废管理", "审批驳回", id, request.comment());
            return;
        }
        throw new BusinessException("审批动作不合法");
    }
}
