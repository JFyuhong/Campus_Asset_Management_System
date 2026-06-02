package com.campus.asset.repository;

import com.campus.asset.dto.AssetRequest;
import com.campus.asset.dto.PageResult;
import com.campus.asset.util.JdbcMaps;
import com.campus.asset.util.KeyHolders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class AssetRepository {
    private final JdbcTemplate jdbc;

    public AssetRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findAll(String keyword, String status, Long categoryId, Long locationId) {
        return findAll(keyword, status, categoryId, locationId, null, null, null, null, null, null, null, null);
    }

    public List<Map<String, Object>> findAll(String keyword,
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
        FilterParts parts = buildFilters(keyword, status, categoryId, locationId,
                healthMin, healthMax, purchaseStart, purchaseEnd, valueMin, valueMax);
        String sql = baseSelect() + parts.whereClause() + orderBy(sortBy, sortOrder);
        return JdbcMaps.rows(jdbc, sql, parts.args().toArray());
    }

    public PageResult<Map<String, Object>> findPage(String keyword,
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
                                                    int page,
                                                    int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = Math.max(1, Math.min(100, pageSize));
        FilterParts parts = buildFilters(keyword, status, categoryId, locationId,
                healthMin, healthMax, purchaseStart, purchaseEnd, valueMin, valueMax);

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM assets a " + parts.whereClause(), Long.class, parts.args().toArray());
        List<Object> args = new ArrayList<>(parts.args());
        args.add(safePageSize);
        args.add((safePage - 1) * safePageSize);
        List<Map<String, Object>> records = JdbcMaps.rows(jdbc,
                baseSelect() + parts.whereClause() + orderBy(sortBy, sortOrder) + " LIMIT ? OFFSET ?",
                args.toArray());
        return new PageResult<>(records, total == null ? 0 : total, safePage, safePageSize);
    }

    private String baseSelect() {
        return """
                SELECT a.id, a.asset_code, a.asset_name, a.category_id, c.name AS category_name,
                       a.brand_model, a.purchase_date, a.asset_value, a.location_id, l.name AS location_name,
                       a.manager_id, u.real_name AS manager_name, a.status, a.health_score,
                       a.description, a.borrow_count, a.repair_count, a.qr_code, a.created_at, a.updated_at
                FROM assets a
                LEFT JOIN asset_categories c ON c.id = a.category_id
                LEFT JOIN asset_locations l ON l.id = a.location_id
                LEFT JOIN users u ON u.id = a.manager_id
                """;
    }

    private FilterParts buildFilters(String keyword,
                                     String status,
                                     Long categoryId,
                                     Long locationId,
                                     Integer healthMin,
                                     Integer healthMax,
                                     LocalDate purchaseStart,
                                     LocalDate purchaseEnd,
                                     BigDecimal valueMin,
                                     BigDecimal valueMax) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (LOWER(a.asset_name) LIKE ? OR LOWER(a.asset_code) LIKE ? OR LOWER(a.brand_model) LIKE ?)");
            String value = "%" + keyword.toLowerCase() + "%";
            args.add(value);
            args.add(value);
            args.add(value);
        }
        if (status != null && !status.isBlank()) {
            where.append(" AND a.status = ?");
            args.add(status);
        }
        if (categoryId != null) {
            where.append(" AND a.category_id = ?");
            args.add(categoryId);
        }
        if (locationId != null) {
            where.append(" AND a.location_id = ?");
            args.add(locationId);
        }
        if (healthMin != null) {
            where.append(" AND a.health_score >= ?");
            args.add(healthMin);
        }
        if (healthMax != null) {
            where.append(" AND a.health_score <= ?");
            args.add(healthMax);
        }
        if (purchaseStart != null) {
            where.append(" AND a.purchase_date >= ?");
            args.add(Date.valueOf(purchaseStart));
        }
        if (purchaseEnd != null) {
            where.append(" AND a.purchase_date <= ?");
            args.add(Date.valueOf(purchaseEnd));
        }
        if (valueMin != null) {
            where.append(" AND a.asset_value >= ?");
            args.add(valueMin);
        }
        if (valueMax != null) {
            where.append(" AND a.asset_value <= ?");
            args.add(valueMax);
        }
        return new FilterParts(where.toString(), args);
    }

    private String orderBy(String sortBy, String sortOrder) {
        String column = switch (sortBy == null ? "" : sortBy) {
            case "assetValue" -> "a.asset_value";
            case "purchaseDate" -> "a.purchase_date";
            case "borrowCount" -> "a.borrow_count";
            case "repairCount" -> "a.repair_count";
            case "healthScore" -> "a.health_score";
            case "createdAt" -> "a.created_at";
            default -> "a.updated_at";
        };
        String direction = "asc".equalsIgnoreCase(sortOrder) ? "ASC" : "DESC";
        return " ORDER BY " + column + " " + direction + ", a.id DESC";
    }

    private record FilterParts(String whereClause, List<Object> args) {
    }

    public Optional<Map<String, Object>> findById(Long id) {
        return JdbcMaps.one(jdbc, """
                SELECT a.id, a.asset_code, a.asset_name, a.category_id, c.name AS category_name,
                       a.brand_model, a.purchase_date, a.asset_value, a.location_id, l.name AS location_name,
                       a.manager_id, u.real_name AS manager_name, a.status, a.health_score,
                       a.description, a.borrow_count, a.repair_count, a.qr_code, a.created_at, a.updated_at
                FROM assets a
                LEFT JOIN asset_categories c ON c.id = a.category_id
                LEFT JOIN asset_locations l ON l.id = a.location_id
                LEFT JOIN users u ON u.id = a.manager_id
                WHERE a.id = ?
                """, id);
    }

    public Optional<Map<String, Object>> findByQrCode(String qrCode) {
        String normalized = qrCode == null ? "" : qrCode.trim();
        String assetCode = normalized.startsWith("QR-") ? normalized.substring(3) : normalized;
        return JdbcMaps.one(jdbc, """
                SELECT a.id, a.asset_code, a.asset_name, a.category_id, c.name AS category_name,
                       a.brand_model, a.purchase_date, a.asset_value, a.location_id, l.name AS location_name,
                       a.manager_id, u.real_name AS manager_name, a.status, a.health_score,
                       a.description, a.borrow_count, a.repair_count, a.qr_code, a.created_at, a.updated_at
                FROM assets a
                LEFT JOIN asset_categories c ON c.id = a.category_id
                LEFT JOIN asset_locations l ON l.id = a.location_id
                LEFT JOIN users u ON u.id = a.manager_id
                WHERE LOWER(a.qr_code) = LOWER(?) OR LOWER(a.asset_code) = LOWER(?)
                """, normalized, assetCode);
    }

    public Long create(AssetRequest request, String status, int healthScore) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO assets (asset_code, asset_name, category_id, brand_model, purchase_date, asset_value,
                                        location_id, manager_id, status, health_score, description, qr_code)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.assetCode());
            ps.setString(2, request.assetName());
            ps.setLong(3, request.categoryId());
            ps.setString(4, request.brandModel());
            ps.setDate(5, request.purchaseDate() == null ? null : Date.valueOf(request.purchaseDate()));
            ps.setBigDecimal(6, request.assetValue());
            ps.setLong(7, request.locationId());
            if (request.managerId() == null) {
                ps.setObject(8, null);
            } else {
                ps.setLong(8, request.managerId());
            }
            ps.setString(9, status);
            ps.setInt(10, healthScore);
            ps.setString(11, request.description());
            ps.setString(12, "QR-" + request.assetCode());
            return ps;
        }, keyHolder);
        return KeyHolders.id(keyHolder);
    }

    public void update(Long id, AssetRequest request, String status, int healthScore) {
        jdbc.update("""
                UPDATE assets
                SET asset_code = ?, asset_name = ?, category_id = ?, brand_model = ?, purchase_date = ?,
                    asset_value = ?, location_id = ?, manager_id = ?, status = ?, health_score = ?,
                    description = ?, qr_code = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                request.assetCode(),
                request.assetName(),
                request.categoryId(),
                request.brandModel(),
                request.purchaseDate() == null ? null : Date.valueOf(request.purchaseDate()),
                request.assetValue(),
                request.locationId(),
                request.managerId(),
                status,
                healthScore,
                request.description(),
                "QR-" + request.assetCode(),
                id);
    }

    public void delete(Long id) {
        jdbc.update("DELETE FROM assets WHERE id = ?", id);
    }

    public void updateStatus(Long id, String status) {
        jdbc.update("UPDATE assets SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", status, id);
    }

    public void markBorrowed(Long id) {
        jdbc.update("""
                UPDATE assets
                SET status = 'BORROWED', borrow_count = borrow_count + 1, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, id);
    }

    public void markRepairing(Long id) {
        jdbc.update("""
                UPDATE assets
                SET status = 'REPAIRING', repair_count = repair_count + 1,
                    health_score = GREATEST(0, health_score - 8), updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, id);
    }

    public void completeRepair(Long id, boolean available) {
        jdbc.update("""
                UPDATE assets
                SET status = ?, health_score = CASE WHEN ? THEN LEAST(100, health_score + 6) ELSE health_score END,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, available ? "AVAILABLE" : "REPAIRING", available, id);
    }

    public void updateHealthScore(Long id, int healthScore) {
        jdbc.update("UPDATE assets SET health_score = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", healthScore, id);
    }

    public int calculateRiskAwareHealth(Long id) {
        Map<String, Object> asset = findById(id).orElseThrow();
        String status = String.valueOf(asset.get("status"));
        if ("SCRAPPED".equals(status) || "LOST".equals(status)) {
            return 0;
        }

        int score = 100;
        Object purchaseValue = asset.get("purchaseDate");
        if (purchaseValue instanceof java.sql.Date date) {
            long years = Math.max(0, ChronoUnit.YEARS.between(date.toLocalDate(), LocalDate.now()));
            score -= (int) Math.min(40, years * 5);
        } else if (purchaseValue instanceof LocalDate localDate) {
            long years = Math.max(0, ChronoUnit.YEARS.between(localDate, LocalDate.now()));
            score -= (int) Math.min(40, years * 5);
        }

        int repairCount = ((Number) asset.getOrDefault("repairCount", 0)).intValue();
        score -= Math.min(40, repairCount * 8);

        BigDecimal assetValue = toBigDecimal(asset.get("assetValue"));
        BigDecimal repairCost = jdbc.queryForObject("""
                SELECT COALESCE(SUM(repair_cost), 0) FROM repair_orders WHERE asset_id = ?
                """, BigDecimal.class, id);
        if (assetValue.compareTo(BigDecimal.ZERO) > 0 && repairCost != null) {
            BigDecimal ratio = repairCost.divide(assetValue, 4, java.math.RoundingMode.HALF_UP);
            score -= Math.min(20, ratio.multiply(BigDecimal.valueOf(20)).intValue());
        }

        Integer damageCount = jdbc.queryForObject("""
                SELECT COUNT(*) FROM borrow_records
                WHERE asset_id = ? AND check_result = 'DAMAGED'
                """, Integer.class, id);
        score -= Math.min(15, (damageCount == null ? 0 : damageCount) * 3);

        if ("REPAIRING".equals(status)) {
            score -= 10;
        }
        return Math.max(0, Math.min(100, score));
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(String.valueOf(value));
    }
}
