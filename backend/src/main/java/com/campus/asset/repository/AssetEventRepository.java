package com.campus.asset.repository;

import com.campus.asset.util.JdbcMaps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class AssetEventRepository {
    private final JdbcTemplate jdbc;

    public AssetEventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void add(Long assetId, Long operatorId, String eventType, String oldStatus, String newStatus, String description) {
        jdbc.update("""
                INSERT INTO asset_status_events (asset_id, operator_id, event_type, old_status, new_status, description)
                VALUES (?, ?, ?, ?, ?, ?)
                """, assetId, operatorId, eventType, oldStatus, newStatus, description);
    }

    public List<Map<String, Object>> findByAsset(Long assetId) {
        return JdbcMaps.rows(jdbc, """
                SELECT e.id, e.asset_id, e.operator_id, u.real_name AS operator_name,
                       e.event_type, e.old_status, e.new_status, e.description, e.created_at
                FROM asset_status_events e
                LEFT JOIN users u ON u.id = e.operator_id
                WHERE e.asset_id = ?
                ORDER BY e.created_at DESC, e.id DESC
                """, assetId);
    }
}
