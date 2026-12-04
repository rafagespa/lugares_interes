package com.lugares.service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lugares.model.Permiso;
import com.lugares.model.Rol;
import com.lugares.repository.PermisoRepository;
import com.lugares.repository.RolRepository;
import com.lugares.web.NotFoundException;
import com.lugares.web.dto.PermisoResponse;
import com.lugares.web.dto.RolRequest;
import com.lugares.web.dto.RolResponse;

@Service
@Transactional
public class RolService {

    private final RolRepository roles;
    private final PermisoRepository permisos;

    public RolService(RolRepository roles, PermisoRepository permisos) {
        this.roles = roles;
        this.permisos = permisos;
    }

    @Transactional(readOnly = true)
    public List<RolResponse> findAll() {
        return roles.findAll().stream()
                .sorted(Comparator.comparing(Rol::getId))
                .map(RolService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RolResponse findById(Long id) {
        return toResponse(Relations.require(roles, id, "Rol"));
    }

    public RolResponse create(RolRequest request) {
        Rol rol = new Rol();
        apply(rol, request);
        return toResponse(roles.save(rol));
    }

    public RolResponse update(Long id, RolRequest request) {
        Rol rol = Relations.require(roles, id, "Rol");
        apply(rol, request);
        return toResponse(rol);
    }

    public void delete(Long id) {
        if (!roles.existsById(id)) {
            throw new NotFoundException("Rol " + id + " was not found");
        }
        roles.deleteById(id);
    }

    private void apply(Rol rol, RolRequest request) {
        Set<Permiso> assigned = Relations.loadAll(request.permisoIds(), permisos, "permisos");
        rol.setNombre(request.nombre().trim());
        rol.getPermisos().clear();
        rol.getPermisos().addAll(assigned);
    }

    static RolResponse toResponse(Rol rol) {
        List<PermisoResponse> permisoResponses = rol.getPermisos().stream()
                .sorted(Comparator.comparing(Permiso::getId))
                .map(PermisoService::toResponse)
                .toList();
        return new RolResponse(rol.getId(), rol.getNombre(), permisoResponses);
    }
}
