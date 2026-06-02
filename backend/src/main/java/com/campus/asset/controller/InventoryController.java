package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.dto.InventoryItemUpdateRequest;
import com.campus.asset.dto.InventoryTaskRequest;
import com.campus.asset.service.InventoryService;
import com.campus.asset.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/tasks")
    public ApiResponse<List<Map<String, Object>>> tasks(HttpServletRequest request) {
        return ApiResponse.ok(inventoryService.tasks(CurrentUser.from(request)));
    }

    @PostMapping("/tasks")
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody InventoryTaskRequest request,
                                                   HttpServletRequest httpRequest) {
        Long id = inventoryService.create(request, CurrentUser.from(httpRequest));
        return ApiResponse.ok(Map.of("id", id));
    }

    @GetMapping("/tasks/{id}/items")
    public ApiResponse<List<Map<String, Object>>> items(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponse.ok(inventoryService.items(id, CurrentUser.from(request)));
    }

    @PutMapping("/items/{id}")
    public ApiResponse<Void> updateItem(@PathVariable Long id,
                                        @Valid @RequestBody InventoryItemUpdateRequest request,
                                        HttpServletRequest httpRequest) {
        inventoryService.updateItem(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @PostMapping("/tasks/{id}/complete")
    public ApiResponse<Void> complete(@PathVariable Long id, HttpServletRequest request) {
        inventoryService.complete(id, CurrentUser.from(request));
        return ApiResponse.ok();
    }
}
