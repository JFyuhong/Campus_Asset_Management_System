package com.campus.asset.service;

import com.campus.asset.dto.LoginRequest;
import com.campus.asset.dto.RegisterRequest;
import com.campus.asset.exception.BusinessException;
import com.campus.asset.repository.UserRepository;
import com.campus.asset.util.PasswordUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final Map<String, Map<String, Object>> sessions = new ConcurrentHashMap<>();

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Map<String, Object> login(LoginRequest request) {
        Map<String, Object> rawUser = userRepository.findRawByUsername(request.username())
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));
        if (!"ENABLED".equals(rawUser.get("status"))) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }
        if (!PasswordUtil.matches(request.password(), String.valueOf(rawUser.get("password")))) {
            throw new BusinessException("用户名或密码错误");
        }
        Map<String, Object> user = sanitize(rawUser);
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, user);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", user);
        return result;
    }

    @Transactional
    public Map<String, Object> register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException(409, "用户名已存在");
        }
        userRepository.create(request, "USER");
        return userRepository.findRawByUsername(request.username())
                .map(this::sanitize)
                .orElseThrow(() -> new BusinessException("注册失败"));
    }

    public void logout(HttpServletRequest request) {
        String token = extractToken(request);
        if (token != null) {
            sessions.remove(token);
        }
    }

    public Map<String, Object> requireCurrentUser(HttpServletRequest request) {
        String token = extractToken(request);
        if (token == null || !sessions.containsKey(token)) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
        return sessions.get(token);
    }

    private String extractToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || authorization.isBlank()) {
            return null;
        }
        if (authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return authorization;
    }

    private Map<String, Object> sanitize(Map<String, Object> rawUser) {
        Map<String, Object> user = new LinkedHashMap<>(rawUser);
        user.remove("password");
        return user;
    }
}
