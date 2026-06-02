package com.campus.asset.dto;

import jakarta.validation.constraints.NotBlank;

public record LocationRequest(
        @NotBlank(message = "不能为空") String name,
        String building,
        String room,
        String manager
) {
}
