package com.campus.asset.repository;

import com.campus.asset.dto.ScrapRequest;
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
public class ScrapRepository {
    private final JdbcTemplate jdbc;

    public ScrapRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findAll() {
        return JdbcMaps.rows(jdbc, """
                SELECT sr.id, sr.asset_id, a.asset_code, a.asset_name, sr.applicant_id,
                       applicant.real_name AS applicant_name, sr.approver_id, approver.real_name AS approver_name,
                       sr.reason, sr.status, sr.result_comment, sr.created_at, sr.approved_at
                FROM scrap_records sr
                JOIN assets a ON a.id = sr.asset_id
                JOIN users applicant ON applicant.id = sr.applicant_id
                LEFT JOIN users approver ON approver.id = sr.approver_id
                ORDER BY sr.created_at DESC, sr.id DESC
                """);
    }

    public Optional<Map<String, Object>> findById(Long id) {
        return JdbcMaps.one(jdbc, """
                SELECT id, asset_id, applicant_id, approver_id, reason, status, result_comment, created_at, approved_at
                FROM scrap_records
                WHERE id = ?
                """, id);
    }

    public Long create(ScrapRequest request, Long applicantId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO scrap_records (asset_id, applicant_id, reason, status)
                    VALUES (?, ?, ?, 'PENDING')
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, request.assetId());
            ps.setLong(2, applicantId);
            ps.setString(3, request.reason());
            return ps;
        }, keyHolder);
        return KeyHolders.id(keyHolder);
    }

    public void approve(Long id, Long approverId, String status, String comment) {
        jdbc.update("""
                UPDATE scrap_records
                SET approver_id = ?, status = ?, result_comment = ?, approved_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, approverId, status, comment, id);
    }
}
