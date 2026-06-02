package com.campus.asset.util;

import com.campus.asset.exception.BusinessException;

import java.util.Arrays;
import java.util.Map;

public final class RoleGuard {
    private RoleGuard() {
    }

    public static void requireAny(Map<String, Object> user, String... roles) {
        String roleCode = String.valueOf(user.get("roleCode"));
        boolean matched = Arrays.stream(roles).anyMatch(roleCode::equals);
        if (!matched) {
            throw new BusinessException(403, "当前角色无权执行该操作");
        }
    }

    public static boolean isAny(Map<String, Object> user, String... roles) {
        String roleCode = String.valueOf(user.get("roleCode"));
        return Arrays.stream(roles).anyMatch(roleCode::equals);
    }
}
