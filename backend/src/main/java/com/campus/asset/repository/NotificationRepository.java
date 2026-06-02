package com.campus.asset.repository;

import com.campus.asset.util.JdbcMaps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Repository
public class NotificationRepository {
    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void add(Long userId, String title, String content, String type, String targetType, Long targetId) {
        jdbc.update("""
                INSERT INTO notifications (user_id, title, content, type, target_type, target_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """, userId, title, content, type, targetType, targetId);
    }

    public void addIfAbsent(Long userId, String title, String content, String type, String targetType, Long targetId) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM notifications
                WHERE user_id = ? AND target_type = ? AND target_id = ? AND type = ?
                """, Integer.class, userId, targetType, targetId, type);
        if (count == null || count == 0) {
            add(userId, title, content, type, targetType, targetId);
        }
    }

    public void addForRoles(String title, String content, String type, String targetType, Long targetId, String... roles) {
        findUserIdsByRoles(roles).forEach(userId -> add(userId, title, content, type, targetType, targetId));
    }

    public List<Long> findUserIdsByRoles(String... roles) {
        String placeholders = String.join(",", Arrays.stream(roles).map(role -> "?").toList());
        return jdbc.queryForList("""
                SELECT id FROM users
                WHERE status = 'ENABLED' AND role_code IN (%s)
                """.formatted(placeholders), Long.class, (Object[]) roles);
    }

    public List<Map<String, Object>> list(Long userId, Boolean unreadOnly) {
        if (Boolean.TRUE.equals(unreadOnly)) {
            return JdbcMaps.rows(jdbc, """
                    SELECT id, user_id, title, content, type, read_flag, target_type, target_id, created_at
                    FROM notifications
                    WHERE user_id = ? AND read_flag = FALSE
                    ORDER BY created_at DESC, id DESC
                    """, userId);
        }
        return JdbcMaps.rows(jdbc, """
                SELECT id, user_id, title, content, type, read_flag, target_type, target_id, created_at
                FROM notifications
                WHERE user_id = ?
                ORDER BY created_at DESC, id DESC
                """, userId);
    }

    public int unreadCount(Long userId) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM notifications WHERE user_id = ? AND read_flag = FALSE
                """, Integer.class, userId);
        return count == null ? 0 : count;
    }

    public void markRead(Long id, Long userId) {
        jdbc.update("UPDATE notifications SET read_flag = TRUE WHERE id = ? AND user_id = ?", id, userId);
    }

    public void markAllRead(Long userId) {
        jdbc.update("UPDATE notifications SET read_flag = TRUE WHERE user_id = ?", userId);
    }
}
