package com.campus.asset.dto;

import jakarta.validation.constraints.NotBlank;

public record BorrowApprovalRequest(
        @NotBlank(message = "不能为空") String action,
        String comment
) {
}
