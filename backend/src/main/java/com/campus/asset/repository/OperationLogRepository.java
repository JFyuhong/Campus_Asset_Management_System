package com.campus.asset.repository;

import com.campus.asset.util.JdbcMaps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class OperationLogRepository {
    private final JdbcTemplate jdbc;

    public OperationLogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void add(Long operatorId, String module, String action, Long targetId, String detail) {
        jdbc.update("""
                INSERT INTO operation_logs (operator_id, module, action, target_id, detail)
                VALUES (?, ?, ?, ?, ?)
                """, operatorId, module, action, targetId, detail);
    }

    public List<Map<String, Object>> latest(int limit) {
        return JdbcMaps.rows(jdbc, """
                SELECT l.id, l.operator_id, u.real_name AS operator_name, l.module, l.action,
                       l.target_id, l.detail, l.created_at
                FROM operation_logs l
                LEFT JOIN users u ON u.id = l.operator_id
                ORDER BY l.created_at DESC, l.id DESC
                LIMIT ?
                """, limit);
    }
}
