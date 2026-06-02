package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.dto.BorrowApplyRequest;
import com.campus.asset.dto.BorrowApprovalRequest;
import com.campus.asset.dto.ReturnCheckRequest;
import com.campus.asset.service.BorrowService;
import com.campus.asset.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class BorrowController {
    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @GetMapping("/api/borrow-applications")
    public ApiResponse<List<Map<String, Object>>> applications(HttpServletRequest httpRequest) {
        return ApiResponse.ok(borrowService.applications(CurrentUser.from(httpRequest)));
    }

    @PostMapping("/api/borrow-applications")
    public ApiResponse<Map<String, Object>> apply(@Valid @RequestBody BorrowApplyRequest request,
                                                  HttpServletRequest httpRequest) {
        Long id = borrowService.apply(request, CurrentUser.from(httpRequest));
        return ApiResponse.ok(Map.of("id", id));
    }

    @PostMapping("/api/borrow-applications/{id}/approval")
    public ApiResponse<Void> approve(@PathVariable Long id,
                                     @Valid @RequestBody BorrowApprovalRequest request,
                                     HttpServletRequest httpRequest) {
        borrowService.approve(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @PostMapping("/api/borrow-applications/{id}/cancel")
    public ApiResponse<Void> cancel(@PathVariable Long id, HttpServletRequest httpRequest) {
        borrowService.cancel(id, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @GetMapping("/api/borrow-records")
    public ApiResponse<List<Map<String, Object>>> records(HttpServletRequest httpRequest) {
        return ApiResponse.ok(borrowService.records(CurrentUser.from(httpRequest)));
    }

    @PostMapping("/api/borrow-records/{id}/return-request")
    public ApiResponse<Void> requestReturn(@PathVariable Long id, HttpServletRequest httpRequest) {
        borrowService.requestReturn(id, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @PostMapping("/api/borrow-records/{id}/return-check")
    public ApiResponse<Void> returnCheck(@PathVariable Long id,
                                         @Valid @RequestBody ReturnCheckRequest request,
                                         HttpServletRequest httpRequest) {
        borrowService.returnCheck(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }
}
