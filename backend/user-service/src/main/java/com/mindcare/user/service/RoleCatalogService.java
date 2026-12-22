package com.mindcare.user.service;

import com.mindcare.user.domain.Role;
import com.mindcare.user.domain.RoleName;
import com.mindcare.user.exception.ApiException;
import com.mindcare.user.repository.RoleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RoleCatalogService {

    private final RoleRepository roleRepository;

    public RoleCatalogService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Transactional
    public void ensureDefaultRoles() {
        for (RoleName roleName : RoleName.values()) {
            roleRepository.findByName(roleName).orElseGet(() -> roleRepository.save(new Role(roleName)));
        }
    }

    @Transactional(readOnly = true)
    public Role requireRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Role missing", "Role " + roleName + " is not configured"));
    }

    @Transactional(readOnly = true)
    public Set<Role> requireRoles(Set<RoleName> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid roles", "At least one role is required");
        }
        return roleNames.stream().map(this::requireRole).collect(Collectors.toSet());
    }

    public Set<RoleName> staffRoles() {
        return EnumSet.of(RoleName.RECEPTIONIST, RoleName.PSYCHIATRIST, RoleName.ADMINISTRATOR, RoleName.PATIENT);
    }
}
