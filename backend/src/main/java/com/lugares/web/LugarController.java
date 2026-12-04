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

import com.lugares.service.LugarService;
import com.lugares.web.dto.LugarRequest;
import com.lugares.web.dto.LugarResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/lugares")
public class LugarController {

    private final LugarService lugares;

    public LugarController(LugarService lugares) {
        this.lugares = lugares;
    }

    @GetMapping
    public List<LugarResponse> list() {
        return lugares.findAll();
    }

    @GetMapping("/{id}")
    public LugarResponse get(@PathVariable Long id) {
        return lugares.findById(id);
    }

    @PostMapping
    public ResponseEntity<LugarResponse> create(@Valid @RequestBody LugarRequest request) {
        LugarResponse created = lugares.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri()).body(created);
    }

    @PutMapping("/{id}")
    public LugarResponse update(@PathVariable Long id, @Valid @RequestBody LugarRequest request) {
        return lugares.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        lugares.delete(id);
        return ResponseEntity.noContent().build();
    }
}
