package com.campus.asset.service;

import com.campus.asset.dto.UserUpdateRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.repository.UserRepository;
import com.campus.asset.util.CurrentUser;
import com.campus.asset.util.RoleGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final OperationLogRepository logRepository;

    public UserService(UserRepository userRepository, OperationLogRepository logRepository) {
        this.userRepository = userRepository;
        this.logRepository = logRepository;
    }

    public List<Map<String, Object>> list(Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN");
        return userRepository.findAll();
    }

    public List<Map<String, Object>> roles() {
        return userRepository.findRoles();
    }

    public List<Map<String, Object>> repairers(Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN", "ASSET_MANAGER", "REPAIRER");
        return userRepository.findRepairers();
    }

    @Transactional
    public void update(Long id, UserUpdateRequest request, Map<String, Object> currentUser) {
        RoleGuard.requireAny(currentUser, "ADMIN");
        if (userRepository.findById(id).isEmpty()) {
            throw new BusinessException("用户不存在");
        }
        userRepository.update(id, request);
        logRepository.add(CurrentUser.id(currentUser), "用户管理", "更新用户", id, request.realName());
    }
}
