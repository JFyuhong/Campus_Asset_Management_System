package com.campus.asset.util;

import org.springframework.jdbc.support.KeyHolder;

import java.util.Map;

public final class KeyHolders {
    private KeyHolders() {
    }

    public static Long id(KeyHolder keyHolder) {
        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("id")) {
            return ((Number) keys.get("id")).longValue();
        }
        return keyHolder.getKey().longValue();
    }
}
