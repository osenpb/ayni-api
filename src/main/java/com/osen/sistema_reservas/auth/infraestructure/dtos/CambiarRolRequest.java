package com.osen.sistema_reservas.auth.infraestructure.dtos;

import jakarta.validation.constraints.NotBlank;

public record CambiarRolRequest(@NotBlank(message = "El rol es requerido") String rol) {}
