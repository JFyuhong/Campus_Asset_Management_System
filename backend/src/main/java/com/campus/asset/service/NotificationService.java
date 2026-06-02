package com.campus.asset.service;

import com.campus.asset.repository.NotificationRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.JdbcMaps;
import com.campus.asset.util.MapValues;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final JdbcTemplate jdbc;

    public NotificationService(NotificationRepository notificationRepository, JdbcTemplate jdbc) {
        this.notificationRepository = notificationRepository;
        this.jdbc = jdbc;
    }

    public Map<String, Object> list(Map<String, Object> currentUser, Boolean unreadOnly) {
        Long userId = CurrentUser.id(currentUser);
        refreshOverdue(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("unread", notificationRepository.unreadCount(userId));
        data.put("records", notificationRepository.list(userId, unreadOnly));
        return data;
    }

    public int unreadCount(Map<String, Object> currentUser) {
        Long userId = CurrentUser.id(currentUser);
        refreshOverdue(userId);
        return notificationRepository.unreadCount(userId);
    }

    public void markRead(Long id, Map<String, Object> currentUser) {
        notificationRepository.markRead(id, CurrentUser.id(currentUser));
    }

    public void markAllRead(Map<String, Object> currentUser) {
        notificationRepository.markAllRead(CurrentUser.id(currentUser));
    }

    private void refreshOverdue(Long userId) {
        List<Map<String, Object>> rows = JdbcMaps.rows(jdbc, """
                SELECT br.id, br.expected_return_date, a.asset_name
                FROM borrow_records br
                JOIN assets a ON a.id = br.asset_id
                WHERE br.borrower_id = ?
                  AND br.return_status IN ('BORROWING', 'RETURN_REQUESTED')
                  AND br.expected_return_date < CURRENT_DATE
                """, userId);
        for (Map<String, Object> row : rows) {
            notificationRepository.addIfAbsent(userId,
                    "资产逾期未还",
                    MapValues.string(row, "assetName") + " 预计归还日期为 " + row.get("expectedReturnDate") + "，请尽快归还。",
                    "OVERDUE",
                    "BORROW_RECORD",
                    MapValues.number(row, "id"));
        }
    }
}
