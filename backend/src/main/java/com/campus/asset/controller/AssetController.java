package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.dto.AssetRequest;
import com.campus.asset.service.AssetService;
import com.campus.asset.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/assets")
public class AssetController {
    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    public ApiResponse<Object> list(@RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(required = false) Long categoryId,
                                    @RequestParam(required = false) Long locationId,
                                    @RequestParam(required = false) Integer healthMin,
                                    @RequestParam(required = false) Integer healthMax,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseStart,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseEnd,
                                    @RequestParam(required = false) BigDecimal valueMin,
                                    @RequestParam(required = false) BigDecimal valueMax,
                                    @RequestParam(required = false) String sortBy,
                                    @RequestParam(required = false) String sortOrder,
                                    @RequestParam(required = false) Integer page,
                                    @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.ok(assetService.list(keyword, status, categoryId, locationId,
                healthMin, healthMax, purchaseStart, purchaseEnd, valueMin, valueMax,
                sortBy, sortOrder, page, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(assetService.detail(id));
    }

    @GetMapping("/qr/{qrCode}")
    public ApiResponse<Map<String, Object>> detailByQr(@PathVariable String qrCode) {
        return ApiResponse.ok(assetService.detailByQrCode(qrCode));
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String status,
                                            @RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) Long locationId,
                                            @RequestParam(required = false) Integer healthMin,
                                            @RequestParam(required = false) Integer healthMax,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseStart,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseEnd,
                                            @RequestParam(required = false) BigDecimal valueMin,
                                            @RequestParam(required = false) BigDecimal valueMax,
                                            @RequestParam(required = false) String sortBy,
                                            @RequestParam(required = false) String sortOrder) {
        String csv = assetService.exportCsv(keyword, status, categoryId, locationId,
                healthMin, healthMax, purchaseStart, purchaseEnd, valueMin, valueMax, sortBy, sortOrder);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("campus-assets.csv", StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> importCsv(@RequestParam("file") MultipartFile file,
                                                      HttpServletRequest httpRequest) {
        return ApiResponse.ok(assetService.importCsv(file, CurrentUser.from(httpRequest)));
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody AssetRequest request,
                                                   HttpServletRequest httpRequest) {
        Long id = assetService.create(request, CurrentUser.from(httpRequest));
        return ApiResponse.ok(Map.of("id", id));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @Valid @RequestBody AssetRequest request,
                                    HttpServletRequest httpRequest) {
        assetService.update(id, request, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest httpRequest) {
        assetService.delete(id, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/lost")
    public ApiResponse<Void> markLost(@PathVariable Long id, HttpServletRequest httpRequest) {
        assetService.markLost(id, CurrentUser.from(httpRequest));
        return ApiResponse.ok();
    }
}
