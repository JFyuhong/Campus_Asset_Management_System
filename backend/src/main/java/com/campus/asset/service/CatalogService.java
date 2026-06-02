package com.campus.asset.service;

import com.campus.asset.dto.CategoryRequest;
import com.campus.asset.dto.LocationRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.CatalogRepository;
import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.RoleGuard;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class CatalogService {
    private final CatalogRepository catalogRepository;
    private final OperationLogRepository logRepository;

    public CatalogService(CatalogRepository catalogRepository, OperationLogRepository logRepository) {
        this.catalogRepository = catalogRepository;
        this.logRepository = logRepository;
    }

    public List<Map<String, Object>> categories() {
        return catalogRepository.categories();
    }

    public List<Map<String, Object>> locations() {
        return catalogRepository.locations();
    }

    @Transactional
    public void createCategory(CategoryRequest request, Map<String, Object> currentUser) {
        requireManager(currentUser);
        catalogRepository.createCategory(request);
        logRepository.add(CurrentUser.id(currentUser), "分类管理", "新增分类", null, request.name());
    }

    @Transactional
    public void updateCategory(Long id, CategoryRequest request, Map<String, Object> currentUser) {
        requireManager(currentUser);
        catalogRepository.updateCategory(id, request);
        logRepository.add(CurrentUser.id(currentUser), "分类管理", "更新分类", id, request.name());
    }

    @Transactional
    public void deleteCategory(Long id, Map<String, Object> currentUser) {
        requireManager(currentUser);
        try {
            catalogRepository.deleteCategory(id);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("分类下仍有关联资产，不能删除");
        }
        logRepository.add(CurrentUser.id(currentUser), "分类管理", "删除分类", id, null);
    }

    @Transactional
    public void createLocation(LocationRequest request, Map<String, Object> currentUser) {
        requireManager(currentUser);
        catalogRepository.createLocation(request);
        logRepository.add(CurrentUser.id(currentUser), "位置管理", "新增位置", null, request.name());
    }

    @Transactional
    public void updateLocation(Long id, LocationRequest request, Map<String, Object> currentUser) {
        requireManager(currentUser);
        catalogRepository.updateLocation(id, request);
        logRepository.add(CurrentUser.id(currentUser), "位置管理", "更新位置", id, request.name());
    }

    @Transactional
    public void deleteLocation(Long id, Map<String, Object> currentUser) {
        requireManager(currentUser);
        try {
            catalogRepository.deleteLocation(id);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("位置下仍有关联资产，不能删除");
        }
        logRepository.add(CurrentUser.id(currentUser), "位置管理", "删除位置", id, null);
    }

    private void requireManager(Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER");
    }
}
