package com.lugares.web.dto;

import java.util.List;

public record UsuarioResponse(Long id, String nombre, List<RolResponse> roles) {
}
