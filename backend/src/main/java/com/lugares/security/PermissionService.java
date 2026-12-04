package com.lugares.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lugares.repository.RolRepository;

@Service
public class PermissionService {

    private final RolRepository roles;

    public PermissionService(RolRepository roles) {
        this.roles = roles;
    }

    @Transactional(readOnly = true)
    public Collection<GrantedAuthority> authoritiesForRoles(List<String> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            return List.of();
        }
        return roles.findPermisoNombresByRolNombres(roleNames).stream()
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .map(GrantedAuthority.class::cast)
                .toList();
    }
}
