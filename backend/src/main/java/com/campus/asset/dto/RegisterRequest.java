package com.campus.asset.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "不能为空") String username,
        @Size(min = 6, message = "长度不能少于 6 位") String password,
        @NotBlank(message = "不能为空") String realName,
        @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "格式不正确") String phone,
        @Email(message = "格式不正确") String email
) {
}
