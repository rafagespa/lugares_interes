package com.lugares.web;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.lugares.service.PermisoService;
import com.lugares.web.dto.PermisoRequest;
import com.lugares.web.dto.PermisoResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/permisos")
public class PermisoController {

    private final PermisoService permisos;

    public PermisoController(PermisoService permisos) {
        this.permisos = permisos;
    }

    @GetMapping
    public List<PermisoResponse> list() {
        return permisos.findAll();
    }

    @GetMapping("/{id}")
    public PermisoResponse get(@PathVariable Long id) {
        return permisos.findById(id);
    }

    @PostMapping
    public ResponseEntity<PermisoResponse> create(@Valid @RequestBody PermisoRequest request) {
        PermisoResponse created = permisos.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri()).body(created);
    }

    @PutMapping("/{id}")
    public PermisoResponse update(@PathVariable Long id, @Valid @RequestBody PermisoRequest request) {
        return permisos.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        permisos.delete(id);
        return ResponseEntity.noContent().build();
    }
}
