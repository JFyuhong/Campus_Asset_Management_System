package com.campus.asset.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AssetRequest(
        @NotBlank(message = "不能为空") String assetCode,
        @NotBlank(message = "不能为空") String assetName,
        @NotNull(message = "不能为空") Long categoryId,
        String brandModel,
        LocalDate purchaseDate,
        @NotNull(message = "不能为空") @DecimalMin(value = "0.0", message = "不能为负数") BigDecimal assetValue,
        @NotNull(message = "不能为空") Long locationId,
        Long managerId,
        String status,
        String description
) {
}
