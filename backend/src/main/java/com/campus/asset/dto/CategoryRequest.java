package com.campus.asset.dto;

import jakarta.validation.constraints.NotBlank;

public record CategoryRequest(
        @NotBlank(message = "不能为空") String name,
        String description
) {
}
