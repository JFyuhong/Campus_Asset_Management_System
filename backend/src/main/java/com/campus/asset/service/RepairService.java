package com.campus.asset.service;

import com.campus.asset.dto.RepairOrderRequest;
import com.campus.asset.dto.RepairUpdateRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.AssetEventRepository;
import com.campus.asset.repository.AssetRepository;
import com.campus.asset.repository.NotificationRepository;
import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.repository.RepairRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.MapValues;
import com.campus.asset.util.RoleGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class RepairService {
    private final RepairRepository repairRepository;
    private final AssetRepository assetRepository;
    private final OperationLogRepository logRepository;
    private final AssetEventRepository eventRepository;
    private final NotificationRepository notificationRepository;

    public RepairService(RepairRepository repairRepository,
                         AssetRepository assetRepository,
                         OperationLogRepository logRepository,
                         AssetEventRepository eventRepository,
                         NotificationRepository notificationRepository) {
        this.repairRepository = repairRepository;
        this.assetRepository = assetRepository;
        this.logRepository = logRepository;
        this.eventRepository = eventRepository;
        this.notificationRepository = notificationRepository;
    }

    public List<Map<String, Object>> list(Map<String, Object> currentUser, String status) {
        boolean onlyAssigned = RoleGuard.isAny(currentUser, "REPAIRER");
        return repairRepository.findAll(CurrentUser.id(currentUser), onlyAssigned, status);
    }

    @Transactional
    public Long create(RepairOrderRequest request, Map<String, Object> currentUser) {
        Map<String, Object> asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new BusinessException("资产不存在"));
        if ("SCRAPPED".equals(MapValues.string(asset, "status")) || "LOST".equals(MapValues.string(asset, "status"))) {
            throw new BusinessException("报废或丢失资产不能发起维修");
        }
        if ("BORROWED".equals(MapValues.string(asset, "status"))) {
            throw new BusinessException("借用中的资产需先归还验收后再进入维修");
        }
        Long id = repairRepository.create(request, CurrentUser.id(currentUser));
        assetRepository.markRepairing(request.assetId());
        assetRepository.updateHealthScore(request.assetId(), assetRepository.calculateRiskAwareHealth(request.assetId()));
        eventRepository.add(request.assetId(), CurrentUser.id(currentUser), "REPAIR_CREATE",
                MapValues.string(asset, "status"), "REPAIRING", "创建维修工单：" + request.problemDescription());
        if (request.repairerId() != null) {
            notificationRepository.add(request.repairerId(), "新的维修工单",
                    MapValues.string(asset, "assetName") + " 已分配给你处理。",
                    "REPAIR", "REPAIR_ORDER", id);
        }
        logRepository.add(CurrentUser.id(currentUser), "维修工单", "新增工单", id, MapValues.string(asset, "assetName"));
        return id;
    }

    @Transactional
    public void update(Long id, RepairUpdateRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER", "REPAIRER");
        Map<String, Object> order = repairRepository.findById(id)
                .orElseThrow(() -> new BusinessException("维修工单不存在"));
        String status = request.status().toUpperCase();
        if (!List.of("PENDING", "PROCESSING", "COMPLETED", "UNREPAIRABLE").contains(status)) {
            throw new BusinessException("维修状态不合法");
        }
        boolean finished = "COMPLETED".equals(status) || "UNREPAIRABLE".equals(status);
        repairRepository.update(id, new RepairUpdateRequest(request.repairerId(), status, request.repairResult(), request.repairCost()), finished);
        if ("COMPLETED".equals(status)) {
            assetRepository.completeRepair(MapValues.number(order, "assetId"), true);
            assetRepository.updateHealthScore(MapValues.number(order, "assetId"), assetRepository.calculateRiskAwareHealth(MapValues.number(order, "assetId")));
            eventRepository.add(MapValues.number(order, "assetId"), CurrentUser.id(currentUser), "REPAIR_COMPLETED",
                    "REPAIRING", "AVAILABLE", request.repairResult());
            notificationRepository.add(MapValues.number(order, "reporterId"),
                    "维修工单已完成", "维修结果：" + request.repairResult(),
                    "REPAIR", "REPAIR_ORDER", id);
        }
        if ("UNREPAIRABLE".equals(status)) {
            assetRepository.completeRepair(MapValues.number(order, "assetId"), false);
            assetRepository.updateHealthScore(MapValues.number(order, "assetId"), assetRepository.calculateRiskAwareHealth(MapValues.number(order, "assetId")));
            eventRepository.add(MapValues.number(order, "assetId"), CurrentUser.id(currentUser), "REPAIR_UNREPAIRABLE",
                    "REPAIRING", "REPAIRING", request.repairResult());
            notificationRepository.addForRoles("资产无法维修",
                    "维修工单 #" + id + " 标记为无法维修，可进入报废流程。",
                    "REPAIR", "REPAIR_ORDER", id, "ADMIN", "ASSET_MANAGER");
        }
        if ("PROCESSING".equals(status) && request.repairerId() != null) {
            notificationRepository.add(request.repairerId(), "维修工单状态更新",
                    "工单 #" + id + " 已进入维修中。",
                    "REPAIR", "REPAIR_ORDER", id);
        }
        logRepository.add(CurrentUser.id(currentUser), "维修工单", "更新状态", id, status);
    }
}
