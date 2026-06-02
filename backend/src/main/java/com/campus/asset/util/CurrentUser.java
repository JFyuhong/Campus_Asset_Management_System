package com.campus.asset.util;

import com.campus.asset.config.WebConfig;
import com.campus.asset.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

public final class CurrentUser {
    private CurrentUser() {
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> from(HttpServletRequest request) {
        Object user = request.getAttribute(WebConfig.CURRENT_USER);
        if (user instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new BusinessException(401, "登录状态已失效，请重新登录");
    }

    public static Long id(Map<String, Object> user) {
        Object value = user.get("id");
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }
}
