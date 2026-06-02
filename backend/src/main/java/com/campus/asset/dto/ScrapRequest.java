package com.campus.asset.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ScrapRequest(
        @NotNull(message = "不能为空") Long assetId,
        @NotBlank(message = "不能为空") String reason
) {
}
