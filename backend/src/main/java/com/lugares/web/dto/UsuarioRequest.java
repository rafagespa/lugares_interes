package com.lugares.web.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank @Size(max = 120) String nombre,
        @NotNull List<Long> rolIds,
        @Size(max = 100) String password) {
}
