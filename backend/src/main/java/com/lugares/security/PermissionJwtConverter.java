package com.lugares.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.stereotype.Component;

@Component
public class PermissionJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final JwtAuthenticationConverter delegate = new JwtAuthenticationConverter();

    public PermissionJwtConverter(PermissionService permissions) {
        delegate.setPrincipalClaimName("nombre");
        delegate.setJwtGrantedAuthoritiesConverter(jwt -> permissions.authoritiesForRoles(jwt.getClaimAsStringList("roles")));
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        return delegate.convert(jwt);
    }
}
