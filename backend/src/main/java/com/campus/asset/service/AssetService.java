package com.campus.asset.service;

import com.campus.asset.dto.AssetRequest;
import com.campus.asset.dto.PageResult;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.AssetEventRepository;
import com.campus.asset.repository.AssetRepository;
import com.campus.asset.repository.BorrowRepository;
import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.repository.RepairRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.MapValues;
import com.campus.asset.util.RoleGuard;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AssetService {
    private static final Set<String> ASSET_STATUSES = Set.of("AVAILABLE", "PENDING", "BORROWED", "REPAIRING", "SCRAPPED", "LOST");
    private final AssetRepository assetRepository;
    private final BorrowRepository borrowRepository;
    private final RepairRepository repairRepository;
    private final OperationLogRepository logRepository;
    private final AssetEventRepository eventRepository;

    public AssetService(AssetRepository assetRepository,
                        BorrowRepository borrowRepository,
                        RepairRepository repairRepository,
                        OperationLogRepository logRepository,
                        AssetEventRepository eventRepository) {
        this.assetRepository = assetRepository;
        this.borrowRepository = borrowRepository;
        this.repairRepository = repairRepository;
        this.logRepository = logRepository;
        this.eventRepository = eventRepository;
    }

    public List<Map<String, Object>> list(String keyword, String status, Long categoryId, Long locationId) {
        return assetRepository.findAll(keyword, status, categoryId, locationId);
    }

    public Object list(String keyword,
                       String status,
                       Long categoryId,
                       Long locationId,
                       Integer healthMin,
                       Integer healthMax,
                       LocalDate purchaseStart,
                       LocalDate purchaseEnd,
                       BigDecimal valueMin,
                       BigDecimal valueMax,
                       String sortBy,
                       String sortOrder,
                       Integer page,
                       Integer pageSize) {
        if (page == null && pageSize == null) {
            return assetRepository.findAll(keyword, status, categoryId, locationId,
                    healthMin, healthMax, purchaseStart, purchaseEnd, valueMin, valueMax, sortBy, sortOrder);
        }
        return assetRepository.findPage(keyword, status, categoryId, locationId,
                healthMin, healthMax, purchaseStart, purchaseEnd, valueMin, valueMax,
                sortBy, sortOrder, page == null ? 1 : page, pageSize == null ? 10 : pageSize);
    }

    public Map<String, Object> detail(Long id) {
        Map<String, Object> asset = assetRepository.findById(id)
                .orElseThrow(() -> new BusinessException("资产不存在"));
        asset.put("borrowRecords", borrowRepository.records().stream()
                .filter(row -> id.equals(MapValues.number(row, "assetId")))
                .toList());
        asset.put("repairOrders", repairRepository.findAll().stream()
                .filter(row -> id.equals(MapValues.number(row, "assetId")))
                .toList());
        asset.put("statusEvents", eventRepository.findByAsset(id));
        return asset;
    }

    public Map<String, Object> detailByQrCode(String qrCode) {
        Map<String, Object> asset = assetRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new BusinessException("未找到对应资产"));
        return detail(MapValues.number(asset, "id"));
    }

    @Transactional
    public Long create(AssetRequest request, Map<String, Object> currentUser) {
        requireManager(currentUser);
        String status = normalizeStatus(request.status(), "AVAILABLE");
        Long id = assetRepository.create(request, status, calculateHealth(request.purchaseDate(), status));
        assetRepository.updateHealthScore(id, assetRepository.calculateRiskAwareHealth(id));
        eventRepository.add(id, CurrentUser.id(currentUser), "CREATE", null, status, "资产入库：" + request.assetName());
        logRepository.add(CurrentUser.id(currentUser), "资产管理", "新增资产", id, request.assetName());
        return id;
    }

    @Transactional
    public void update(Long id, AssetRequest request, Map<String, Object> currentUser) {
        requireManager(currentUser);
        Map<String, Object> oldAsset = assetRepository.findById(id).orElseThrow(() -> new BusinessException("资产不存在"));
        String oldStatus = MapValues.string(oldAsset, "status");
        String status = normalizeStatus(request.status(), "AVAILABLE");
        assetRepository.update(id, request, status, calculateHealth(request.purchaseDate(), status));
        assetRepository.updateHealthScore(id, assetRepository.calculateRiskAwareHealth(id));
        if (!status.equals(oldStatus)) {
            eventRepository.add(id, CurrentUser.id(currentUser), "MANUAL_STATUS_UPDATE", oldStatus, status,
                    "手动更新资产状态：" + request.assetName());
        }
        logRepository.add(CurrentUser.id(currentUser), "资产管理", "更新资产", id, request.assetName());
    }

    @Transactional
    public void delete(Long id, Map<String, Object> currentUser) {
        requireManager(currentUser);
        Map<String, Object> asset = assetRepository.findById(id).orElseThrow(() -> new BusinessException("资产不存在"));
        String status = MapValues.string(asset, "status");
        if ("BORROWED".equals(status) || "PENDING".equals(status) || "REPAIRING".equals(status)) {
            throw new BusinessException("资产处于业务流转中，不能删除");
        }
        try {
            assetRepository.delete(id);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("资产已产生业务记录，不能物理删除，可改为报废状态");
        }
        logRepository.add(CurrentUser.id(currentUser), "资产管理", "删除资产", id, MapValues.string(asset, "assetName"));
    }

    @Transactional
    public void markLost(Long id, Map<String, Object> currentUser) {
        requireManager(currentUser);
        Map<String, Object> asset = assetRepository.findById(id).orElseThrow(() -> new BusinessException("资产不存在"));
        if ("SCRAPPED".equals(MapValues.string(asset, "status"))) {
            throw new BusinessException("已报废资产不能登记丢失");
        }
        assetRepository.updateStatus(id, "LOST");
        assetRepository.updateHealthScore(id, assetRepository.calculateRiskAwareHealth(id));
        eventRepository.add(id, CurrentUser.id(currentUser), "LOST", MapValues.string(asset, "status"), "LOST",
                "登记丢失：" + MapValues.string(asset, "assetName"));
        logRepository.add(CurrentUser.id(currentUser), "资产管理", "登记丢失", id, MapValues.string(asset, "assetName"));
    }

    public String exportCsv(String keyword,
                            String status,
                            Long categoryId,
                            Long locationId,
                            Integer healthMin,
                            Integer healthMax,
                            LocalDate purchaseStart,
                            LocalDate purchaseEnd,
                            BigDecimal valueMin,
                            BigDecimal valueMax,
                            String sortBy,
                            String sortOrder) {
        List<Map<String, Object>> rows = assetRepository.findAll(keyword, status, categoryId, locationId,
                healthMin, healthMax, purchaseStart, purchaseEnd, valueMin, valueMax, sortBy, sortOrder);
        StringBuilder builder = new StringBuilder();
        builder.append('\ufeff');
        builder.append("assetCode,assetName,categoryId,locationId,brandModel,purchaseDate,assetValue,status,description,categoryName,locationName,healthScore,borrowCount,repairCount,qrCode\n");
        for (Map<String, Object> row : rows) {
            builder.append(csv(row.get("assetCode"))).append(',')
                    .append(csv(row.get("assetName"))).append(',')
                    .append(csv(row.get("categoryId"))).append(',')
                    .append(csv(row.get("locationId"))).append(',')
                    .append(csv(row.get("brandModel"))).append(',')
                    .append(csv(row.get("purchaseDate"))).append(',')
                    .append(csv(row.get("assetValue"))).append(',')
                    .append(csv(row.get("status"))).append(',')
                    .append(csv(row.get("description"))).append(',')
                    .append(csv(row.get("categoryName"))).append(',')
                    .append(csv(row.get("locationName"))).append(',')
                    .append(csv(row.get("healthScore"))).append(',')
                    .append(csv(row.get("borrowCount"))).append(',')
                    .append(csv(row.get("repairCount"))).append(',')
                    .append(csv(row.get("qrCode"))).append('\n');
        }
        return builder.toString();
    }

    @Transactional
    public Map<String, Object> importCsv(MultipartFile file, Map<String, Object> currentUser) {
        requireManager(currentUser);
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8).replace("\uFEFF", "");
            String[] lines = content.split("\\r?\\n");
            int success = 0;
            List<String> errors = new ArrayList<>();
            for (int i = 1; i < lines.length; i++) {
                if (lines[i].isBlank()) {
                    continue;
                }
                List<String> columns = parseCsvLine(lines[i]);
                try {
                    AssetRequest request = new AssetRequest(
                            value(columns, 0),
                            value(columns, 1),
                            Long.valueOf(value(columns, 2)),
                            value(columns, 4),
                            value(columns, 5).isBlank() ? null : LocalDate.parse(value(columns, 5)),
                            new BigDecimal(value(columns, 6).isBlank() ? "0" : value(columns, 6)),
                            Long.valueOf(value(columns, 3)),
                            null,
                            value(columns, 7).isBlank() ? "AVAILABLE" : value(columns, 7),
                            value(columns, 8)
                    );
                    Long id = assetRepository.create(request, normalizeStatus(request.status(), "AVAILABLE"),
                            calculateHealth(request.purchaseDate(), normalizeStatus(request.status(), "AVAILABLE")));
                    assetRepository.updateHealthScore(id, assetRepository.calculateRiskAwareHealth(id));
                    eventRepository.add(id, CurrentUser.id(currentUser), "CSV_IMPORT", null, normalizeStatus(request.status(), "AVAILABLE"),
                            "CSV 批量导入资产：" + request.assetName());
                    success++;
                } catch (Exception ex) {
                    errors.add("第 " + (i + 1) + " 行导入失败：" + ex.getMessage());
                }
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", success);
            result.put("failed", errors.size());
            result.put("errors", errors);
            logRepository.add(CurrentUser.id(currentUser), "资产管理", "批量导入", null,
                    "成功 " + success + " 条，失败 " + errors.size() + " 条");
            return result;
        } catch (IOException ex) {
            throw new BusinessException("读取上传文件失败");
        }
    }

    private String csv(Object value) {
        String raw = value == null ? "" : String.valueOf(value);
        return "\"" + raw.replace("\"", "\"\"") + "\"";
    }

    private List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == ',' && !quoted) {
                result.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        result.add(current.toString().trim());
        return result;
    }

    private String value(List<String> columns, int index) {
        return index < columns.size() && columns.get(index) != null ? columns.get(index) : "";
    }

    private void requireManager(Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
    }

    private String normalizeStatus(String status, String defaultStatus) {
        String normalized = status == null || status.isBlank() ? defaultStatus : status;
        if (!ASSET_STATUSES.contains(normalized)) {
            throw new BusinessException("资产状态不合法");
        }
        return normalized;
    }

    private int calculateHealth(LocalDate purchaseDate, String status) {
        if ("SCRAPPED".equals(status) || "LOST".equals(status)) {
            return 0;
        }
        int score = 100;
        if (purchaseDate != null) {
            long years = Math.max(0, ChronoUnit.YEARS.between(purchaseDate, LocalDate.now()));
            score -= (int) Math.min(45, years * 5);
        }
        if ("REPAIRING".equals(status)) {
            score -= 20;
        }
        return Math.max(0, Math.min(100, score));
    }
}
