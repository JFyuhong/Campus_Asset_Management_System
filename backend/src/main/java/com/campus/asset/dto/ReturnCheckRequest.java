package com.campus.asset.dto;

import jakarta.validation.constraints.NotBlank;

public record ReturnCheckRequest(
        @NotBlank(message = "不能为空") String checkResult,
        String damageDescription
) {
}
