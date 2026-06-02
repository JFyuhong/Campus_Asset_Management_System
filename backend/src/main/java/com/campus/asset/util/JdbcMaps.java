package com.campus.asset.util;

import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class JdbcMaps {
    private JdbcMaps() {
    }

    public static List<Map<String, Object>> rows(JdbcTemplate jdbc, String sql, Object... args) {
        return jdbc.query(sql, (rs, rowNum) -> {
            ResultSetMetaData metaData = rs.getMetaData();
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= metaData.getColumnCount(); i++) {
                row.put(toLowerCamel(metaData.getColumnLabel(i)), rs.getObject(i));
            }
            return row;
        }, args);
    }

    public static Optional<Map<String, Object>> one(JdbcTemplate jdbc, String sql, Object... args) {
        List<Map<String, Object>> rows = rows(jdbc, sql, args);
        return rows.stream().findFirst();
    }

    private static String toLowerCamel(String label) throws SQLException {
        String normalized = label.replace("`", "").replace("\"", "");
        if (!normalized.contains("_")) {
            return normalized.substring(0, 1).toLowerCase() + normalized.substring(1);
        }
        String[] parts = normalized.toLowerCase().split("_");
        StringBuilder builder = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                builder.append(parts[i].substring(0, 1).toUpperCase()).append(parts[i].substring(1));
            }
        }
        return builder.toString();
    }
}
