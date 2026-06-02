package com.campus.asset.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record BorrowApplyRequest(
        @NotNull(message = "不能为空") Long assetId,
        @NotNull(message = "不能为空") @FutureOrPresent(message = "不能早于当前日期") LocalDate startDate,
        @NotNull(message = "不能为空") LocalDate expectedReturnDate,
        @NotBlank(message = "不能为空") String reason
) {
}
