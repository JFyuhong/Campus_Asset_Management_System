package com.campus.asset.dto;

import jakarta.validation.constraints.NotBlank;

public record InventoryItemUpdateRequest(
        @NotBlank(message = "不能为空") String checkStatus,
        Long actualLocationId,
        String description
) {
}
