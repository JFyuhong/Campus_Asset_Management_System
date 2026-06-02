package com.campus.asset.controller;

import com.campus.asset.dto.ApiResponse;
import com.campus.asset.dto.UserUpdateRequest;
import com.campus.asset.service.UserService;
import com.campus.asset.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(HttpServletRequest request) {
        return ApiResponse.ok(userService.list(CurrentUser.from(request)));
    }

    @GetMapping("/roles")
    public ApiResponse<List<Map<String, Object>>> roles() {
        return ApiResponse.ok(userService.roles());
    }

    @GetMapping("/repairers")
    public ApiResponse<List<Map<String, Object>>> repairers(HttpServletRequest request) {
        return ApiResponse.ok(userService.repairers(CurrentUser.from(request)));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @Valid @RequestBody UserUpdateRequest updateRequest,
                                    HttpServletRequest request) {
        userService.update(id, updateRequest, CurrentUser.from(request));
        return ApiResponse.ok();
    }
}
