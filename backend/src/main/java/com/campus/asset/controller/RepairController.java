package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.dto.RepairOrderRequest;
import com.campus.asset.dto.RepairUpdateRequest;
import com.campus.asset.service.RepairService;
import com.campus.asset.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/repair-orders")
public class RepairController {
    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(required = false) String status,
                                                       HttpServletRequest request) {
        return ApiResponse.ok(repairService.list(CurrentUser.from(request), status));
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody RepairOrderRequest request,
                                                   HttpServletRequest httpRequest) {
        Long id = repairService.create(request, CurrentUser.from(httpRequest));
        return ApiResponse.ok(Map.of("id", id));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @Valid @RequestBody RepairUpdateRequest request,
                                    HttpServletRequest httpRequest) {
        repairService.update(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }
}
