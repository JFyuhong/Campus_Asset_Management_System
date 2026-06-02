package com.campus.asset.repository;

import com.campus.asset.dto.RepairOrderRequest;
import com.campus.asset.dto.RepairUpdateRequest;
import com.campus.asset.util.JdbcMaps;
import com.campus.asset.util.KeyHolders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class RepairRepository {
    private final JdbcTemplate jdbc;

    public RepairRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findAll() {
        return findAll(null, false, null);
    }

    public List<Map<String, Object>> findAll(Long repairerId, boolean onlyAssigned, String status) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (onlyAssigned) {
            where.append(" AND ro.repairer_id = ?");
            args.add(repairerId);
        }
        if (status != null && !status.isBlank()) {
            where.append(" AND ro.status = ?");
            args.add(status);
        }
        return JdbcMaps.rows(jdbc, """
                SELECT ro.id, ro.asset_id, a.asset_code, a.asset_name, ro.reporter_id,
                       reporter.real_name AS reporter_name, ro.repairer_id, repairer.real_name AS repairer_name,
                       ro.source_type, ro.problem_description, ro.status, ro.repair_result,
                       ro.repair_cost, ro.created_at, ro.completed_at
                FROM repair_orders ro
                JOIN assets a ON a.id = ro.asset_id
                JOIN users reporter ON reporter.id = ro.reporter_id
                LEFT JOIN users repairer ON repairer.id = ro.repairer_id
                %s
                ORDER BY ro.created_at DESC, ro.id DESC
                """.formatted(where), args.toArray());
    }

    public Optional<Map<String, Object>> findById(Long id) {
        return JdbcMaps.one(jdbc, """
                SELECT id, asset_id, reporter_id, repairer_id, source_type, problem_description,
                       status, repair_result, repair_cost, created_at, completed_at
                FROM repair_orders
                WHERE id = ?
                """, id);
    }

    public Long create(RepairOrderRequest request, Long reporterId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO repair_orders (asset_id, reporter_id, repairer_id, source_type,
                                               problem_description, status, repair_cost)
                    VALUES (?, ?, ?, ?, ?, 'PENDING', ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, request.assetId());
            ps.setLong(2, reporterId);
            ps.setObject(3, request.repairerId());
            ps.setString(4, request.sourceType() == null || request.sourceType().isBlank() ? "MANUAL" : request.sourceType());
            ps.setString(5, request.problemDescription());
            ps.setBigDecimal(6, request.repairCost() == null ? BigDecimal.ZERO : request.repairCost());
            return ps;
        }, keyHolder);
        return KeyHolders.id(keyHolder);
    }

    public void update(Long id, RepairUpdateRequest request, boolean finished) {
        jdbc.update("""
                UPDATE repair_orders
                SET repairer_id = ?, status = ?, repair_result = ?, repair_cost = ?,
                    completed_at = CASE WHEN ? THEN CURRENT_TIMESTAMP ELSE completed_at END
                WHERE id = ?
                """,
                request.repairerId(),
                request.status(),
                request.repairResult(),
                request.repairCost() == null ? BigDecimal.ZERO : request.repairCost(),
                finished,
                id);
    }
}
