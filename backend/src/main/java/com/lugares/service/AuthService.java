package com.lugares.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lugares.model.Usuario;
import com.lugares.repository.UsuarioRepository;
import com.lugares.security.JwtService;
import com.lugares.web.UnauthorizedException;
import com.lugares.web.dto.LoginRequest;
import com.lugares.web.dto.LoginResponse;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String dummyHash;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode("invalid-password-placeholder");
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarios.findByNombre(request.username()).orElse(null);
        String hash = usuario == null || usuario.getPasswordHash() == null ? dummyHash : usuario.getPasswordHash();
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (usuario == null || usuario.getPasswordHash() == null || !matches) {
            throw new UnauthorizedException("Invalid username or password");
        }
        return new LoginResponse(jwtService.issue(usuario));
    }
}
