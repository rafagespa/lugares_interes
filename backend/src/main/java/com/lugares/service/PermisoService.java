package com.lugares.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lugares.model.Permiso;
import com.lugares.repository.PermisoRepository;
import com.lugares.web.NotFoundException;
import com.lugares.web.dto.PermisoRequest;
import com.lugares.web.dto.PermisoResponse;

@Service
@Transactional
public class PermisoService {

    private final PermisoRepository permisos;

    public PermisoService(PermisoRepository permisos) {
        this.permisos = permisos;
    }

    @Transactional(readOnly = true)
    public List<PermisoResponse> findAll() {
        return permisos.findAll().stream()
                .sorted(Comparator.comparing(Permiso::getId))
                .map(PermisoService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PermisoResponse findById(Long id) {
        return toResponse(Relations.require(permisos, id, "Permiso"));
    }

    public PermisoResponse create(PermisoRequest request) {
        Permiso permiso = new Permiso();
        permiso.setNombre(request.nombre().trim());
        return toResponse(permisos.save(permiso));
    }

    public PermisoResponse update(Long id, PermisoRequest request) {
        Permiso permiso = Relations.require(permisos, id, "Permiso");
        permiso.setNombre(request.nombre().trim());
        return toResponse(permiso);
    }

    public void delete(Long id) {
        if (!permisos.existsById(id)) {
            throw new NotFoundException("Permiso " + id + " was not found");
        }
        permisos.deleteById(id);
    }

    static PermisoResponse toResponse(Permiso permiso) {
        return new PermisoResponse(permiso.getId(), permiso.getNombre());
    }
}
