package com.campus.asset.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UserUpdateRequest(
        @NotBlank(message = "不能为空") String realName,
        @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "格式不正确") String phone,
        @Email(message = "格式不正确") String email,
        @NotBlank(message = "不能为空") String roleCode,
        @NotBlank(message = "不能为空") String status
) {
}
