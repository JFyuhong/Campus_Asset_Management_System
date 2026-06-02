package com.campus.asset.service;

import com.campus.asset.dto.InventoryItemUpdateRequest;
import com.campus.asset.dto.InventoryTaskRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.AssetEventRepository;
import com.campus.asset.repository.AssetRepository;
import com.campus.asset.repository.InventoryRepository;
import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.MapValues;
import com.campus.asset.util.RoleGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class InventoryService {
    private static final Set<String> CHECK_STATUSES = Set.of("UNCHECKED", "NORMAL", "MISSING", "DAMAGED", "LOCATION_MISMATCH");
    private final InventoryRepository inventoryRepository;
    private final AssetRepository assetRepository;
    private final AssetEventRepository eventRepository;
    private final OperationLogRepository logRepository;

    public InventoryService(InventoryRepository inventoryRepository,
                            AssetRepository assetRepository,
                            AssetEventRepository eventRepository,
                            OperationLogRepository logRepository) {
        this.inventoryRepository = inventoryRepository;
        this.assetRepository = assetRepository;
        this.eventRepository = eventRepository;
        this.logRepository = logRepository;
    }

    public List<Map<String, Object>> tasks(Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        return inventoryRepository.tasks();
    }

    public List<Map<String, Object>> items(Long taskId, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        inventoryRepository.findTask(taskId).orElseThrow(() -> new BusinessException("盘点任务不存在"));
        return inventoryRepository.items(taskId);
    }

    @Transactional
    public Long create(InventoryTaskRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        Long id = inventoryRepository.createTask(request, CurrentUser.id(currentUser));
        inventoryRepository.populateItems(id, request.locationId());
        logRepository.add(CurrentUser.id(currentUser), "资产盘点", "创建盘点任务", id, request.title());
        return id;
    }

    @Transactional
    public void updateItem(Long itemId, InventoryItemUpdateRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        String status = request.checkStatus().toUpperCase();
        if (!CHECK_STATUSES.contains(status)) {
            throw new BusinessException("盘点状态不合法");
        }
        Map<String, Object> item = inventoryRepository.findItem(itemId)
                .orElseThrow(() -> new BusinessException("盘点明细不存在"));
        InventoryItemUpdateRequest normalized = new InventoryItemUpdateRequest(status, request.actualLocationId(), request.description());
        inventoryRepository.updateItem(itemId, normalized, CurrentUser.id(currentUser));
        Long assetId = MapValues.number(item, "assetId");
        Map<String, Object> asset = assetRepository.findById(assetId).orElseThrow(() -> new BusinessException("资产不存在"));
        if ("MISSING".equals(status)) {
            assetRepository.updateStatus(assetId, "LOST");
            assetRepository.updateHealthScore(assetId, assetRepository.calculateRiskAwareHealth(assetId));
            eventRepository.add(assetId, CurrentUser.id(currentUser), "INVENTORY_MISSING",
                    MapValues.string(asset, "status"), "LOST", "盘点发现资产缺失：" + request.description());
        } else if ("DAMAGED".equals(status)) {
            assetRepository.markRepairing(assetId);
            assetRepository.updateHealthScore(assetId, assetRepository.calculateRiskAwareHealth(assetId));
            eventRepository.add(assetId, CurrentUser.id(currentUser), "INVENTORY_DAMAGED",
                    MapValues.string(asset, "status"), "REPAIRING", "盘点发现资产损坏：" + request.description());
        } else if ("LOCATION_MISMATCH".equals(status)) {
            eventRepository.add(assetId, CurrentUser.id(currentUser), "INVENTORY_LOCATION_MISMATCH",
                    MapValues.string(asset, "status"), MapValues.string(asset, "status"), "盘点发现位置不符：" + request.description());
        } else if ("NORMAL".equals(status)) {
            eventRepository.add(assetId, CurrentUser.id(currentUser), "INVENTORY_NORMAL",
                    MapValues.string(asset, "status"), MapValues.string(asset, "status"), "盘点正常");
        }
        logRepository.add(CurrentUser.id(currentUser), "资产盘点", "更新盘点明细", itemId, status);
    }

    @Transactional
    public void complete(Long taskId, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
        inventoryRepository.findTask(taskId).orElseThrow(() -> new BusinessException("盘点任务不存在"));
        inventoryRepository.completeTask(taskId);
        logRepository.add(CurrentUser.id(currentUser), "资产盘点", "完成盘点任务", taskId, null);
    }
}
