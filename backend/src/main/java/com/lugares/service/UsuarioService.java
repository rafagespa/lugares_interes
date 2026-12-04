package com.lugares.service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lugares.model.Rol;
import com.lugares.model.Usuario;
import com.lugares.repository.RolRepository;
import com.lugares.repository.UsuarioRepository;
import com.lugares.web.BadRequestException;
import com.lugares.web.NotFoundException;
import com.lugares.web.dto.RolResponse;
import com.lugares.web.dto.UsuarioRequest;
import com.lugares.web.dto.UsuarioResponse;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> findAll() {
        return usuarios.findAll().stream()
                .sorted(Comparator.comparing(Usuario::getId))
                .map(UsuarioService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse findById(Long id) {
        return toResponse(Relations.require(usuarios, id, "Usuario"));
    }

    public UsuarioResponse create(UsuarioRequest request) {
        Usuario usuario = new Usuario();
        apply(usuario, request, true);
        return toResponse(usuarios.save(usuario));
    }

    public UsuarioResponse update(Long id, UsuarioRequest request) {
        Usuario usuario = Relations.require(usuarios, id, "Usuario");
        apply(usuario, request, false);
        return toResponse(usuario);
    }

    public void delete(Long id) {
        if (!usuarios.existsById(id)) {
            throw new NotFoundException("Usuario " + id + " was not found");
        }
        usuarios.deleteById(id);
    }

    private void apply(Usuario usuario, UsuarioRequest request, boolean creating) {
        Set<Rol> assigned = Relations.loadAll(request.rolIds(), roles, "roles");
        usuario.setNombre(request.nombre().trim());
        usuario.getRoles().clear();
        usuario.getRoles().addAll(assigned);
        applyPassword(usuario, request.password(), creating);
    }

    private void applyPassword(Usuario usuario, String password, boolean creating) {
        if (password == null || password.isBlank()) {
            if (creating) {
                throw new BadRequestException("Password is required");
            }
            return;
        }
        if (password.length() < 8) {
            throw new BadRequestException("Password must be between 8 and 100 characters");
        }
        usuario.setPasswordHash(passwordEncoder.encode(password));
    }

    private static UsuarioResponse toResponse(Usuario usuario) {
        List<RolResponse> rolResponses = usuario.getRoles().stream()
                .sorted(Comparator.comparing(Rol::getId))
                .map(RolService::toResponse)
                .toList();
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), rolResponses);
    }
}
