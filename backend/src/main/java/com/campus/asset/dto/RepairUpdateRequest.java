package com.campus.asset.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record RepairUpdateRequest(
        Long repairerId,
        @NotBlank(message = "不能为空") String status,
        String repairResult,
        @DecimalMin(value = "0.0", message = "不能为负数") BigDecimal repairCost
) {
}
