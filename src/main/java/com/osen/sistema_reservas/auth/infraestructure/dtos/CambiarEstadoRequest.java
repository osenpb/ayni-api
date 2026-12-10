package com.osen.sistema_reservas.auth.infraestructure.dtos;

import jakarta.validation.constraints.NotNull;

public record CambiarEstadoRequest(@NotNull(message = "Indica si la cuenta queda activa") Boolean activo) {}
