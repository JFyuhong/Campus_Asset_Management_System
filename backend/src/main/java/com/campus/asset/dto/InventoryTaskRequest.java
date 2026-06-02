package com.campus.asset.dto;

import jakarta.validation.constraints.NotBlank;

public record InventoryTaskRequest(
        @NotBlank(message = "不能为空") String title,
        Long locationId,
        String remark
) {
}
