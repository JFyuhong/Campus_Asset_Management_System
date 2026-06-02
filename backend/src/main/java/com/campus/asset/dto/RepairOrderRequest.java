package com.campus.asset.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RepairOrderRequest(
        @NotNull(message = "不能为空") Long assetId,
        Long repairerId,
        String sourceType,
        @NotBlank(message = "不能为空") String problemDescription,
        @DecimalMin(value = "0.0", message = "不能为负数") BigDecimal repairCost
) {
}
