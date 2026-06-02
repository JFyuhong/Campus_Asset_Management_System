package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.service.NotificationService;
import com.campus.asset.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(required = false) Boolean unreadOnly,
                                                 HttpServletRequest request) {
        return ApiResponse.ok(notificationService.list(CurrentUser.from(request), unreadOnly));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Object>> unreadCount(HttpServletRequest request) {
        return ApiResponse.ok(Map.of("count", notificationService.unreadCount(CurrentUser.from(request))));
    }

    @PostMapping("/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable Long id, HttpServletRequest request) {
        notificationService.markRead(id, CurrentUser.from(request));
        return ApiResponse.ok();
    }

    @PostMapping("/read-all")
    public ApiResponse<Void> markAllRead(HttpServletRequest request) {
        notificationService.markAllRead(CurrentUser.from(request));
        return ApiResponse.ok();
    }
}
