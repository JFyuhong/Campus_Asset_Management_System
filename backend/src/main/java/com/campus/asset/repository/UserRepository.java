package com.campus.asset.repository;

import com.campus.asset.dto.RegisterRequest;
import com.campus.asset.dto.UserUpdateRequest;
import com.campus.asset.util.JdbcMaps;
import com.campus.asset.util.PasswordUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Map<String, Object>> findRawByUsername(String username) {
        return JdbcMaps.one(jdbc, """
                SELECT id, username, password, real_name, phone, email, role_code, status, created_at, updated_at
                FROM users
                WHERE username = ?
                """, username);
    }

    public Optional<Map<String, Object>> findById(Long id) {
        return JdbcMaps.one(jdbc, """
                SELECT id, username, real_name, phone, email, role_code, status, created_at, updated_at
                FROM users
                WHERE id = ?
                """, id);
    }

    public List<Map<String, Object>> findAll() {
        return JdbcMaps.rows(jdbc, """
                SELECT u.id, u.username, u.real_name, u.phone, u.email, u.role_code, r.name AS role_name,
                       u.status, u.created_at, u.updated_at
                FROM users u
                LEFT JOIN roles r ON r.code = u.role_code
                ORDER BY u.id
                """);
    }

    public List<Map<String, Object>> findRepairers() {
        return JdbcMaps.rows(jdbc, """
                SELECT id, username, real_name, phone, email, role_code, status
                FROM users
                WHERE role_code = 'REPAIRER' AND status = 'ENABLED'
                ORDER BY real_name
                """);
    }

    public List<Map<String, Object>> findRoles() {
        return JdbcMaps.rows(jdbc, "SELECT id, code, name FROM roles ORDER BY id");
    }

    public boolean existsByUsername(String username) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        return count != null && count > 0;
    }

    public void create(RegisterRequest request, String roleCode) {
        jdbc.update("""
                INSERT INTO users (username, password, real_name, phone, email, role_code, status)
                VALUES (?, ?, ?, ?, ?, ?, 'ENABLED')
                """,
                request.username(),
                PasswordUtil.hash(request.password()),
                request.realName(),
                request.phone(),
                request.email(),
                roleCode);
    }

    public void update(Long id, UserUpdateRequest request) {
        jdbc.update("""
                UPDATE users
                SET real_name = ?, phone = ?, email = ?, role_code = ?, status = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                request.realName(),
                request.phone(),
                request.email(),
                request.roleCode(),
                request.status(),
                id);
    }
}
