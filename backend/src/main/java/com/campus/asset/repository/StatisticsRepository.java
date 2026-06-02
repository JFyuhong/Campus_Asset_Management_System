package com.campus.asset.repository;

import com.campus.asset.util.JdbcMaps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StatisticsRepository {
    private final JdbcTemplate jdbc;

    public StatisticsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> overview() {
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("assetTotal", count("SELECT COUNT(*) FROM assets"));
        overview.put("available", count("SELECT COUNT(*) FROM assets WHERE status = 'AVAILABLE'"));
        overview.put("borrowed", count("SELECT COUNT(*) FROM assets WHERE status = 'BORROWED'"));
        overview.put("repairing", count("SELECT COUNT(*) FROM assets WHERE status = 'REPAIRING'"));
        overview.put("pendingApplications", count("SELECT COUNT(*) FROM borrow_applications WHERE status = 'PENDING'"));
        overview.put("overdue", count("SELECT COUNT(*) FROM borrow_records WHERE return_status = 'BORROWING' AND expected_return_date < CURRENT_DATE"));
        overview.put("totalValue", jdbc.queryForObject("SELECT COALESCE(SUM(asset_value), 0) FROM assets", Object.class));
        return overview;
    }

    public List<Map<String, Object>> assetStatus() {
        return JdbcMaps.rows(jdbc, """
                SELECT status AS name, COUNT(*) AS metric_value
                FROM assets
                GROUP BY status
                ORDER BY metric_value DESC
                """);
    }

    public List<Map<String, Object>> categoryAssets() {
        return JdbcMaps.rows(jdbc, """
                SELECT c.name AS name, COUNT(a.id) AS metric_value
                FROM asset_categories c
                LEFT JOIN assets a ON a.category_id = c.id
                GROUP BY c.id, c.name
                ORDER BY metric_value DESC
                """);
    }

    public List<Map<String, Object>> borrowTrend() {
        return JdbcMaps.rows(jdbc, """
                SELECT borrow_date AS name, COUNT(*) AS metric_value
                FROM borrow_records
                WHERE borrow_date >= ?
                GROUP BY borrow_date
                ORDER BY borrow_date
                """, Date.valueOf(LocalDate.now().minusDays(6)));
    }

    public List<Map<String, Object>> repairStatus() {
        return JdbcMaps.rows(jdbc, """
                SELECT status AS name, COUNT(*) AS metric_value
                FROM repair_orders
                GROUP BY status
                ORDER BY metric_value DESC
                """);
    }

    public List<Map<String, Object>> popularAssets() {
        return JdbcMaps.rows(jdbc, """
                SELECT asset_name AS name, borrow_count AS metric_value, asset_code, health_score
                FROM assets
                ORDER BY borrow_count DESC, id DESC
                LIMIT 6
                """);
    }

    public List<Map<String, Object>> riskAssets() {
        return JdbcMaps.rows(jdbc, """
                SELECT asset_name AS name, health_score AS metric_value, asset_code,
                       repair_count, borrow_count, status
                FROM assets
                WHERE status <> 'SCRAPPED'
                ORDER BY health_score ASC, repair_count DESC, asset_value DESC
                LIMIT 10
                """);
    }

    public List<Map<String, Object>> categoryValue() {
        return JdbcMaps.rows(jdbc, """
                SELECT c.name AS name, COALESCE(SUM(a.asset_value), 0) AS metric_value
                FROM asset_categories c
                LEFT JOIN assets a ON a.category_id = c.id
                GROUP BY c.id, c.name
                ORDER BY metric_value DESC
                """);
    }

    public List<Map<String, Object>> repairCostTrend() {
        return JdbcMaps.rows(jdbc, """
                SELECT CAST(created_at AS DATE) AS name, COALESCE(SUM(repair_cost), 0) AS metric_value
                FROM repair_orders
                WHERE created_at >= ?
                GROUP BY CAST(created_at AS DATE)
                ORDER BY CAST(created_at AS DATE)
                """, Date.valueOf(LocalDate.now().minusDays(29)));
    }

    public List<Map<String, Object>> turnoverRanking() {
        List<Map<String, Object>> rows = JdbcMaps.rows(jdbc, """
                SELECT asset_name AS name, asset_code, borrow_count, created_at
                FROM assets
                ORDER BY borrow_count DESC, id DESC
                """);
        rows.forEach(row -> {
            LocalDate createdDate = toDate(row.get("createdAt"));
            long days = createdDate == null ? 1 : Math.max(1, ChronoUnit.DAYS.between(createdDate, LocalDate.now()));
            double rate = ((Number) row.getOrDefault("borrowCount", 0)).doubleValue() / days;
            row.put("value", Math.round(rate * 1000.0) / 1000.0);
            row.remove("createdAt");
        });
        return rows.stream()
                .sorted((left, right) -> {
                    int byRate = Double.compare(
                            ((Number) right.get("value")).doubleValue(),
                            ((Number) left.get("value")).doubleValue());
                    if (byRate != 0) {
                        return byRate;
                    }
                    return Long.compare(
                            ((Number) right.getOrDefault("borrowCount", 0)).longValue(),
                            ((Number) left.getOrDefault("borrowCount", 0)).longValue());
                })
                .limit(10)
                .toList();
    }

    public List<Map<String, Object>> overdueRanking() {
        return JdbcMaps.rows(jdbc, """
                SELECT u.real_name AS name, COUNT(*) AS metric_value, u.username
                FROM borrow_records br
                JOIN users u ON u.id = br.borrower_id
                WHERE br.return_status = 'OVERDUE_RETURNED'
                   OR (br.return_status IN ('BORROWING', 'RETURN_REQUESTED') AND br.expected_return_date < CURRENT_DATE)
                GROUP BY u.id, u.real_name, u.username
                ORDER BY metric_value DESC
                LIMIT 10
                """);
    }

    private Integer count(String sql) {
        Integer value = jdbc.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }

    private LocalDate toDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof Date date) {
            return date.toLocalDate();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().toLocalDate();
        }
        return null;
    }
}
