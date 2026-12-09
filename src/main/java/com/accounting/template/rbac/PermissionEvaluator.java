package com.accounting.template.rbac;

import org.springframework.beans.factory.annotation.Autowired;
import com.accounting.template.model.Pengguna;
import com.accounting.template.service.RoleAksesService;
import com.accounting.template.repository.PenggunaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("perm")
public class PermissionEvaluator {

    @Autowired
    private PenggunaRepository penggunaRepository;
    @Autowired
    private RoleAksesService roleAksesService;

    public String currentRoleCode() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return "";

        String username = auth.getName();
        Optional<Pengguna> pengguna = penggunaRepository.findByUsername(username);
        if (pengguna.isPresent()) {
            return pengguna.get().getRole();
        }
        return auth.getAuthorities().stream()
            .map(a -> a.getAuthority().replace("ROLE_", ""))
            .findFirst()
            .orElse("");
    }

    /** Cek apakah user login punya permission tertentu */
    public boolean has(Permission permission) {
        return roleAksesService.getPermissionNames(currentRoleCode()).contains(permission.name());
    }

    public boolean hasAny(Permission... permissions) {
        for (Permission permission : permissions) {
            if (has(permission)) {
                return true;
            }
        }
        return false;
    }

    /** Shorthand untuk Thymeleaf: ${perm.can('GUDANG_VIEW')} */
    public boolean can(String permissionName) {
        try {
            return has(Permission.valueOf(permissionName));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public boolean canAny(String... permissionNames) {
        for (String permissionName : permissionNames) {
            if (can(permissionName)) {
                return true;
            }
        }
        return false;
    }

    public String roleName() {
        return roleAksesService.getDisplayName(currentRoleCode());
    }
}
