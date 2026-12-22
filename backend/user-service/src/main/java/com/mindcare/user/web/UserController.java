package com.mindcare.user.web;

import com.mindcare.user.domain.RoleName;
import com.mindcare.user.dto.CreateStaffRequest;
import com.mindcare.user.dto.UpdateUserRolesRequest;
import com.mindcare.user.dto.UpdateUserStatusRequest;
import com.mindcare.user.dto.UserResponse;
import com.mindcare.user.service.UserAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User account management")
@SecurityRequirement(name = "bearer-jwt")
public class UserController {

    private final UserAccountService userAccountService;

    public UserController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's account")
    public UserResponse me(Authentication authentication) {
        return userAccountService.getByEmail(authentication.getName());
    }

    @GetMapping
    @Operation(summary = "List user accounts with pagination and filters")
    public Page<UserResponse> list(
            @RequestParam(name = "email", required = false) String email,
            @RequestParam(name = "role", required = false) RoleName role,
            @RequestParam(name = "active", required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return userAccountService.listUsers(email, role, active, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user account by id")
    public UserResponse get(@PathVariable("id") Long id) {
        return userAccountService.getUser(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a staff or patient account as an administrator")
    public UserResponse create(@Valid @RequestBody CreateStaffRequest request) {
        return userAccountService.createAccount(request);
    }

    @PutMapping("/{id}/roles")
    @Operation(summary = "Replace the roles assigned to a user")
    public UserResponse updateRoles(@PathVariable("id") Long id, @Valid @RequestBody UpdateUserRolesRequest request) {
        return userAccountService.updateRoles(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a user account")
    public UserResponse updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateUserStatusRequest request,
            Authentication authentication
    ) {
        return userAccountService.updateStatus(id, request, authentication.getName());
    }
}
