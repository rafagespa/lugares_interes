package com.lugares.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lugares.model.Categoria;
import com.lugares.model.Lugar;
import com.lugares.repository.CategoriaRepository;
import com.lugares.repository.LugarRepository;
import com.lugares.web.NotFoundException;
import com.lugares.web.dto.LugarRequest;
import com.lugares.web.dto.LugarResponse;

@Service
@Transactional
public class LugarService {

    private final LugarRepository lugares;
    private final CategoriaRepository categorias;

    public LugarService(LugarRepository lugares, CategoriaRepository categorias) {
        this.lugares = lugares;
        this.categorias = categorias;
    }

    @Transactional(readOnly = true)
    public List<LugarResponse> findAll() {
        return lugares.findAll().stream()
                .sorted(Comparator.comparing(Lugar::getId))
                .map(LugarService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LugarResponse findById(Long id) {
        return toResponse(require(id));
    }

    public LugarResponse create(LugarRequest request) {
        Lugar lugar = new Lugar();
        apply(lugar, request);
        return toResponse(lugares.save(lugar));
    }

    public LugarResponse update(Long id, LugarRequest request) {
        Lugar lugar = require(id);
        apply(lugar, request);
        return toResponse(lugar);
    }

    public void delete(Long id) {
        if (!lugares.existsById(id)) {
            throw new NotFoundException("Lugar " + id + " was not found");
        }
        lugares.deleteById(id);
    }

    private Lugar require(Long id) {
        return lugares.findById(id).orElseThrow(() -> new NotFoundException("Lugar " + id + " was not found"));
    }

    private void apply(Lugar lugar, LugarRequest request) {
        Categoria categoria = categorias.findById(request.categoriaId())
                .orElseThrow(() -> new NotFoundException("Categoria " + request.categoriaId() + " was not found"));
        lugar.setNombre(request.nombre().trim());
        lugar.setDescripcion(request.descripcion().trim());
        lugar.setLatitud(request.latitud());
        lugar.setLongitud(request.longitud());
        lugar.setCategoria(categoria);
    }

    private static LugarResponse toResponse(Lugar lugar) {
        Categoria categoria = lugar.getCategoria();
        return new LugarResponse(
                lugar.getId(),
                lugar.getNombre(),
                lugar.getDescripcion(),
                lugar.getLatitud(),
                lugar.getLongitud(),
                categoria.getId(),
                categoria.getNombre());
    }
}
