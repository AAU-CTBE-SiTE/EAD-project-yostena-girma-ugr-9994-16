package com.mindcare.user.service;

import com.mindcare.user.domain.Role;
import com.mindcare.user.domain.RoleName;
import com.mindcare.user.domain.User;
import com.mindcare.user.dto.CreateStaffRequest;
import com.mindcare.user.dto.UpdateUserRolesRequest;
import com.mindcare.user.dto.UpdateUserStatusRequest;
import com.mindcare.user.dto.UserResponse;
import com.mindcare.user.exception.ApiException;
import com.mindcare.user.mapper.UserMapper;
import com.mindcare.user.repository.UserRepository;
import com.mindcare.user.repository.UserSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
public class UserAccountService {

    private final UserRepository userRepository;
    private final RoleCatalogService roleCatalogService;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(
            UserRepository userRepository,
            RoleCatalogService roleCatalogService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleCatalogService = roleCatalogService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(String email, RoleName role, Boolean active, Pageable pageable) {
        return userRepository.findAll(UserSpecifications.withFilters(email, role, active), pageable)
                .map(UserMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return UserMapper.toResponse(requireUser(id));
    }

    @Transactional(readOnly = true)
    public UserResponse getByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found", "No user exists for the authenticated account"));
        return UserMapper.toResponse(user);
    }

    @Transactional
    public UserResponse createAccount(CreateStaffRequest request) {
        String email = AuthService.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered", "An account with this email already exists");
        }
        if (!roleCatalogService.staffRoles().contains(request.role())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role", "Unsupported role assignment");
        }

        Role role = roleCatalogService.requireRole(request.role());
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhoneNumber(AuthService.blankToNull(request.phoneNumber()));
        user.setActive(true);
        user.setRoles(new HashSet<>(Set.of(role)));
        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateRoles(Long id, UpdateUserRolesRequest request) {
        User user = requireUser(id);
        user.setRoles(new HashSet<>(roleCatalogService.requireRoles(request.roles())));
        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateStatus(Long id, UpdateUserStatusRequest request, String actorEmail) {
        User user = requireUser(id);
        if (user.getEmail().equalsIgnoreCase(actorEmail) && Boolean.FALSE.equals(request.active())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status change", "You cannot deactivate your own account");
        }
        user.setActive(request.active());
        return UserMapper.toResponse(userRepository.save(user));
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found", "No user exists with id " + id));
    }
}
