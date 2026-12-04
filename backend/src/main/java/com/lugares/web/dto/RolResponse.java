package com.lugares.web.dto;

import java.util.List;

public record RolResponse(Long id, String nombre, List<PermisoResponse> permisos) {
}
