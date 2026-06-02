package com.campus.asset.dto;

import java.util.List;

public record PageResult<T>(
        List<T> records,
        long total,
        int page,
        int pageSize
) {
}
