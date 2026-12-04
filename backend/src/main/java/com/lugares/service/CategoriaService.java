package com.lugares.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lugares.model.Categoria;
import com.lugares.repository.CategoriaRepository;
import com.lugares.web.NotFoundException;
import com.lugares.web.dto.CategoriaRequest;
import com.lugares.web.dto.CategoriaResponse;

@Service
@Transactional
public class CategoriaService {

    private final CategoriaRepository categorias;

    public CategoriaService(CategoriaRepository categorias) {
        this.categorias = categorias;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> findAll() {
        return categorias.findAll().stream()
                .sorted(Comparator.comparing(Categoria::getId))
                .map(CategoriaService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse findById(Long id) {
        return toResponse(Relations.require(categorias, id, "Categoria"));
    }

    public CategoriaResponse create(CategoriaRequest request) {
        Categoria categoria = new Categoria();
        categoria.setNombre(request.nombre().trim());
        return toResponse(categorias.save(categoria));
    }

    public CategoriaResponse update(Long id, CategoriaRequest request) {
        Categoria categoria = Relations.require(categorias, id, "Categoria");
        categoria.setNombre(request.nombre().trim());
        return toResponse(categoria);
    }

    public void delete(Long id) {
        if (!categorias.existsById(id)) {
            throw new NotFoundException("Categoria " + id + " was not found");
        }
        categorias.deleteById(id);
    }

    static CategoriaResponse toResponse(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre());
    }
}
