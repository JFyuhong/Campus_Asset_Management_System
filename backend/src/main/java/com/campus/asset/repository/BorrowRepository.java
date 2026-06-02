package com.campus.asset.repository;

import com.campus.asset.dto.BorrowApplyRequest;
import com.campus.asset.util.JdbcMaps;
import com.campus.asset.util.KeyHolders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class BorrowRepository {
    private final JdbcTemplate jdbc;

    public BorrowRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> applications() {
        return applications(null, false);
    }

    public List<Map<String, Object>> applications(Long applicantId, boolean onlyMine) {
        String ownerWhere = onlyMine ? " WHERE ba.applicant_id = ? " : "";
        return JdbcMaps.rows(jdbc, """
                SELECT ba.id, ba.asset_id, a.asset_code, a.asset_name, ba.applicant_id,
                       applicant.real_name AS applicant_name, ba.start_date, ba.expected_return_date,
                       ba.reason, ba.status, ba.approver_id, approver.real_name AS approver_name,
                       ba.approve_comment, ba.created_at, ba.approved_at
                FROM borrow_applications ba
                JOIN assets a ON a.id = ba.asset_id
                JOIN users applicant ON applicant.id = ba.applicant_id
                LEFT JOIN users approver ON approver.id = ba.approver_id
                %s
                ORDER BY ba.created_at DESC, ba.id DESC
                """.formatted(ownerWhere), onlyMine ? new Object[]{applicantId} : new Object[]{});
    }

    public Optional<Map<String, Object>> findApplication(Long id) {
        return JdbcMaps.one(jdbc, """
                SELECT id, asset_id, applicant_id, start_date, expected_return_date, reason, status,
                       approver_id, approve_comment, created_at, approved_at
                FROM borrow_applications
                WHERE id = ?
                """, id);
    }

    public Long createApplication(BorrowApplyRequest request, Long applicantId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO borrow_applications (asset_id, applicant_id, start_date, expected_return_date, reason, status)
                    VALUES (?, ?, ?, ?, ?, 'PENDING')
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, request.assetId());
            ps.setLong(2, applicantId);
            ps.setDate(3, Date.valueOf(request.startDate()));
            ps.setDate(4, Date.valueOf(request.expectedReturnDate()));
            ps.setString(5, request.reason());
            return ps;
        }, keyHolder);
        return KeyHolders.id(keyHolder);
    }

    public void approveApplication(Long id, Long approverId, String status, String comment) {
        jdbc.update("""
                UPDATE borrow_applications
                SET status = ?, approver_id = ?, approve_comment = ?, approved_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, status, approverId, comment, id);
    }

    public Long createRecord(Long applicationId, Long assetId, Long borrowerId, LocalDate startDate, LocalDate expectedReturnDate) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO borrow_records (application_id, asset_id, borrower_id, borrow_date, expected_return_date, return_status)
                    VALUES (?, ?, ?, ?, ?, 'BORROWING')
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, applicationId);
            ps.setLong(2, assetId);
            ps.setLong(3, borrowerId);
            ps.setDate(4, Date.valueOf(startDate));
            ps.setDate(5, Date.valueOf(expectedReturnDate));
            return ps;
        }, keyHolder);
        return KeyHolders.id(keyHolder);
    }

    public List<Map<String, Object>> records() {
        return JdbcMaps.rows(jdbc, """
                SELECT br.id, br.application_id, br.asset_id, a.asset_code, a.asset_name,
                       br.borrower_id, borrower.real_name AS borrower_name, br.borrow_date,
                       br.expected_return_date, br.actual_return_date, br.return_requested_at, br.return_status,
                       br.overdue_days, br.check_result, br.damage_description,
                       br.created_at, br.updated_at
                FROM borrow_records br
                JOIN assets a ON a.id = br.asset_id
                JOIN users borrower ON borrower.id = br.borrower_id
                ORDER BY br.created_at DESC, br.id DESC
                """);
    }

    public List<Map<String, Object>> records(Long borrowerId, boolean onlyMine) {
        String ownerWhere = onlyMine ? " WHERE br.borrower_id = ? " : "";
        return JdbcMaps.rows(jdbc, """
                SELECT br.id, br.application_id, br.asset_id, a.asset_code, a.asset_name,
                       br.borrower_id, borrower.real_name AS borrower_name, br.borrow_date,
                       br.expected_return_date, br.actual_return_date, br.return_requested_at,
                       br.return_status, br.overdue_days, br.check_result, br.damage_description,
                       br.created_at, br.updated_at
                FROM borrow_records br
                JOIN assets a ON a.id = br.asset_id
                JOIN users borrower ON borrower.id = br.borrower_id
                %s
                ORDER BY br.created_at DESC, br.id DESC
                """.formatted(ownerWhere), onlyMine ? new Object[]{borrowerId} : new Object[]{});
    }

    public Optional<Map<String, Object>> findRecord(Long id) {
        return JdbcMaps.one(jdbc, """
                SELECT id, application_id, asset_id, borrower_id, borrow_date, expected_return_date,
                       actual_return_date, return_requested_at, return_status, overdue_days, check_result, damage_description
                FROM borrow_records
                WHERE id = ?
                """, id);
    }

    public Optional<Map<String, Object>> findActiveRecordByAsset(Long assetId) {
        return JdbcMaps.one(jdbc, """
                SELECT id, application_id, asset_id, borrower_id, borrow_date, expected_return_date,
                       actual_return_date, return_requested_at, return_status, overdue_days, check_result, damage_description
                FROM borrow_records
                WHERE asset_id = ? AND return_status = 'BORROWING'
                ORDER BY id DESC
                LIMIT 1
                """, assetId);
    }

    public void requestReturn(Long id) {
        jdbc.update("""
                UPDATE borrow_records
                SET return_status = 'RETURN_REQUESTED',
                    return_requested_at = CURRENT_TIMESTAMP,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, id);
    }

    public void completeRecord(Long id, LocalDate actualReturnDate, int overdueDays, String checkResult, String damageDescription) {
        jdbc.update("""
                UPDATE borrow_records
                SET actual_return_date = ?, return_status = ?, overdue_days = ?,
                    check_result = ?, damage_description = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                Date.valueOf(actualReturnDate),
                overdueDays > 0 ? "OVERDUE_RETURNED" : "RETURNED",
                overdueDays,
                checkResult,
                damageDescription,
                id);
    }
}
