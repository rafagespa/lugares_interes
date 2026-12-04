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

import com.lugares.service.RolService;
import com.lugares.web.dto.RolRequest;
import com.lugares.web.dto.RolResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/roles")
public class RolController {

    private final RolService roles;

    public RolController(RolService roles) {
        this.roles = roles;
    }

    @GetMapping
    public List<RolResponse> list() {
        return roles.findAll();
    }

    @GetMapping("/{id}")
    public RolResponse get(@PathVariable Long id) {
        return roles.findById(id);
    }

    @PostMapping
    public ResponseEntity<RolResponse> create(@Valid @RequestBody RolRequest request) {
        RolResponse created = roles.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri()).body(created);
    }

    @PutMapping("/{id}")
    public RolResponse update(@PathVariable Long id, @Valid @RequestBody RolRequest request) {
        return roles.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        roles.delete(id);
        return ResponseEntity.noContent().build();
    }
}
