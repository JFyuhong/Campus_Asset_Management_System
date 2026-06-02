package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.dto.ScrapApprovalRequest;
import com.campus.asset.dto.ScrapRequest;
import com.campus.asset.service.ScrapService;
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
@RequestMapping("/api/scrap-records")
public class ScrapController {
    private final ScrapService scrapService;

    public ScrapController(ScrapService scrapService) {
        this.scrapService = scrapService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(HttpServletRequest request) {
        return ApiResponse.ok(scrapService.list(CurrentUser.from(request)));
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody ScrapRequest request,
                                                   HttpServletRequest httpRequest) {
        Long id = scrapService.create(request, CurrentUser.from(httpRequest));
        return ApiResponse.ok(Map.of("id", id));
    }

    @PostMapping("/{id}/approval")
    public ApiResponse<Void> approve(@PathVariable Long id,
                                     @Valid @RequestBody ScrapApprovalRequest request,
                                     HttpServletRequest httpRequest) {
        scrapService.approve(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }
}
