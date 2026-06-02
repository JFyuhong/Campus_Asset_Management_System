package com.campus.asset.repository;

import com.campus.asset.dto.CategoryRequest;
import com.campus.asset.dto.LocationRequest;
import com.campus.asset.util.JdbcMaps;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class CatalogRepository {
    private final JdbcTemplate jdbc;

    public CatalogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> categories() {
        return JdbcMaps.rows(jdbc, """
                SELECT c.id, c.name, c.description, COUNT(a.id) AS asset_count, c.created_at
                FROM asset_categories c
                LEFT JOIN assets a ON a.category_id = c.id
                GROUP BY c.id, c.name, c.description, c.created_at
                ORDER BY c.id
                """);
    }

    public List<Map<String, Object>> locations() {
        return JdbcMaps.rows(jdbc, """
                SELECT l.id, l.name, l.building, l.room, l.manager, COUNT(a.id) AS asset_count, l.created_at
                FROM asset_locations l
                LEFT JOIN assets a ON a.location_id = l.id
                GROUP BY l.id, l.name, l.building, l.room, l.manager, l.created_at
                ORDER BY l.id
                """);
    }

    public void createCategory(CategoryRequest request) {
        jdbc.update("INSERT INTO asset_categories (name, description) VALUES (?, ?)", request.name(), request.description());
    }

    public void updateCategory(Long id, CategoryRequest request) {
        jdbc.update("UPDATE asset_categories SET name = ?, description = ? WHERE id = ?", request.name(), request.description(), id);
    }

    public void deleteCategory(Long id) {
        jdbc.update("DELETE FROM asset_categories WHERE id = ?", id);
    }

    public void createLocation(LocationRequest request) {
        jdbc.update("""
                INSERT INTO asset_locations (name, building, room, manager)
                VALUES (?, ?, ?, ?)
                """, request.name(), request.building(), request.room(), request.manager());
    }

    public void updateLocation(Long id, LocationRequest request) {
        jdbc.update("""
                UPDATE asset_locations
                SET name = ?, building = ?, room = ?, manager = ?
                WHERE id = ?
                """, request.name(), request.building(), request.room(), request.manager(), id);
    }

    public void deleteLocation(Long id) {
        jdbc.update("DELETE FROM asset_locations WHERE id = ?", id);
    }
}
