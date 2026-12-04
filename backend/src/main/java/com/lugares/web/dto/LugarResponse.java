package com.lugares.web.dto;

public record LugarResponse(
        Long id,
        String nombre,
        String descripcion,
        double latitud,
        double longitud,
        Long categoriaId,
        String categoriaNombre) {
}
