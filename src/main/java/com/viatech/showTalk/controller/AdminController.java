package com.viatech.showTalk.controller;

import com.viatech.showTalk.DTO.RegisterResponse;
import com.viatech.showTalk.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasAuthority('SCOPE_ROLE_ADMIN')")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public Page<RegisterResponse> getUsers(
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return userService.getUsers(pageable);
    }

    @PutMapping("/{id}/moderator")
    public RegisterResponse promoteToModerator(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return userService.promoteToModerator(id, jwt.getClaim("userId"));
    }
}
