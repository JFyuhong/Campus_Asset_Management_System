package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.dto.CategoryRequest;
import com.campus.asset.dto.LocationRequest;
import com.campus.asset.service.CatalogService;
import com.campus.asset.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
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
public class CatalogController {
    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/api/categories")
    public ApiResponse<List<Map<String, Object>>> categories() {
        return ApiResponse.ok(catalogService.categories());
    }

    @PostMapping("/api/categories")
    public ApiResponse<Void> createCategory(@Valid @RequestBody CategoryRequest request, HttpServletRequest httpRequest) {
        catalogService.createCategory(request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @PutMapping("/api/categories/{id}")
    public ApiResponse<Void> updateCategory(@PathVariable Long id,
                                            @Valid @RequestBody CategoryRequest request,
                                            HttpServletRequest httpRequest) {
        catalogService.updateCategory(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @DeleteMapping("/api/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id, HttpServletRequest httpRequest) {
        catalogService.deleteCategory(id, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @GetMapping("/api/locations")
    public ApiResponse<List<Map<String, Object>>> locations() {
        return ApiResponse.ok(catalogService.locations());
    }

    @PostMapping("/api/locations")
    public ApiResponse<Void> createLocation(@Valid @RequestBody LocationRequest request, HttpServletRequest httpRequest) {
        catalogService.createLocation(request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @PutMapping("/api/locations/{id}")
    public ApiResponse<Void> updateLocation(@PathVariable Long id,
                                            @Valid @RequestBody LocationRequest request,
                                            HttpServletRequest httpRequest) {
        catalogService.updateLocation(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @DeleteMapping("/api/locations/{id}")
    public ApiResponse<Void> deleteLocation(@PathVariable Long id, HttpServletRequest httpRequest) {
        catalogService.deleteLocation(id, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }
}
