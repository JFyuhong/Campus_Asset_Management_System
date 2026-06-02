package com.campus.asset.repository;

import com.campus.asset.dto.InventoryItemUpdateRequest;
import com.campus.asset.dto.InventoryTaskRequest;
import com.campus.asset.util.JdbcMaps;
import com.campus.asset.util.KeyHolders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class InventoryRepository {
    private final JdbcTemplate jdbc;

    public InventoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> tasks() {
        return JdbcMaps.rows(jdbc, """
                SELECT t.id, t.title, t.location_id, l.name AS location_name, t.status,
                       t.creator_id, u.real_name AS creator_name, t.remark,
                       t.created_at, t.completed_at,
                       COUNT(i.id) AS item_total,
                       SUM(CASE WHEN i.check_status <> 'UNCHECKED' THEN 1 ELSE 0 END) AS checked_count
                FROM inventory_tasks t
                LEFT JOIN asset_locations l ON l.id = t.location_id
                LEFT JOIN users u ON u.id = t.creator_id
                LEFT JOIN inventory_items i ON i.task_id = t.id
                GROUP BY t.id, t.title, t.location_id, l.name, t.status, t.creator_id, u.real_name,
                         t.remark, t.created_at, t.completed_at
                ORDER BY t.created_at DESC, t.id DESC
                """);
    }

    public Optional<Map<String, Object>> findTask(Long id) {
        return JdbcMaps.one(jdbc, """
                SELECT id, title, location_id, status, creator_id, remark, created_at, completed_at
                FROM inventory_tasks WHERE id = ?
                """, id);
    }

    public Long createTask(InventoryTaskRequest request, Long creatorId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO inventory_tasks (title, location_id, status, creator_id, remark)
                    VALUES (?, ?, 'OPEN', ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.title());
            ps.setObject(2, request.locationId());
            ps.setLong(3, creatorId);
            ps.setString(4, request.remark());
            return ps;
        }, keyHolder);
        return KeyHolders.id(keyHolder);
    }

    public void populateItems(Long taskId, Long locationId) {
        if (locationId == null) {
            jdbc.update("""
                    INSERT INTO inventory_items (task_id, asset_id, check_status)
                    SELECT ?, id, 'UNCHECKED'
                    FROM assets
                    WHERE status <> 'SCRAPPED'
                    """, taskId);
            return;
        }
        jdbc.update("""
                INSERT INTO inventory_items (task_id, asset_id, check_status)
                SELECT ?, id, 'UNCHECKED'
                FROM assets
                WHERE location_id = ? AND status <> 'SCRAPPED'
                """, taskId, locationId);
    }

    public List<Map<String, Object>> items(Long taskId) {
        return JdbcMaps.rows(jdbc, """
                SELECT i.id, i.task_id, i.asset_id, a.asset_code, a.asset_name, a.status AS asset_status,
                       a.location_id AS planned_location_id, planned.name AS planned_location_name,
                       i.actual_location_id, actual.name AS actual_location_name,
                       i.check_status, i.description, i.checked_by, checker.real_name AS checked_by_name,
                       i.checked_at
                FROM inventory_items i
                JOIN assets a ON a.id = i.asset_id
                LEFT JOIN asset_locations planned ON planned.id = a.location_id
                LEFT JOIN asset_locations actual ON actual.id = i.actual_location_id
                LEFT JOIN users checker ON checker.id = i.checked_by
                WHERE i.task_id = ?
                ORDER BY i.id
                """, taskId);
    }

    public Optional<Map<String, Object>> findItem(Long itemId) {
        return JdbcMaps.one(jdbc, """
                SELECT i.id, i.task_id, i.asset_id, i.check_status, i.actual_location_id,
                       i.description, i.checked_by, i.checked_at, a.location_id AS planned_location_id
                FROM inventory_items i
                JOIN assets a ON a.id = i.asset_id
                WHERE i.id = ?
                """, itemId);
    }

    public void updateItem(Long itemId, InventoryItemUpdateRequest request, Long checkerId) {
        jdbc.update("""
                UPDATE inventory_items
                SET check_status = ?, actual_location_id = ?, description = ?,
                    checked_by = ?, checked_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, request.checkStatus(), request.actualLocationId(), request.description(), checkerId, itemId);
    }

    public void completeTask(Long taskId) {
        jdbc.update("""
                UPDATE inventory_tasks
                SET status = 'COMPLETED', completed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, taskId);
    }
}
