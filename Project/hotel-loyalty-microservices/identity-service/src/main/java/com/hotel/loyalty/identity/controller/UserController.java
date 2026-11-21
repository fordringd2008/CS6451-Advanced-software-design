package com.hotel.loyalty.identity.controller;

import com.hotel.loyalty.identity.common.Result;
import com.hotel.loyalty.identity.service.UserService;
import com.hotel.loyalty.identity.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * User account reads. A guest may read only their own account; a manager may read any.
 *
 * @since 2.0
 */
@Tag(name = "Users", description = "User account information")
@RestController
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Get one user")
    @GetMapping("/api/users/{uid}")
    public Result<UserVO> get(@PathVariable String uid) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean manager = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_MANAGER".equals(a.getAuthority()));
        if (!manager && !uid.equals(auth.getName())) {
            throw new AccessDeniedException("Not your resource");
        }
        return Result.success(userService.getUser(uid));
    }

    @Operation(summary = "List users (manager)")
    @GetMapping("/api/admin/users")
    public Result<List<UserVO>> list() {
        return Result.success(userService.listUsers());
    }
}
