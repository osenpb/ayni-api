package com.osen.sistema_reservas.core.reserva.application.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motivo con el que la administración cancela una reserva; se muestra al huésped. */
public record CancelarReservaRequest(
        @NotBlank(message = "Indica el motivo de la cancelación")
        @Size(min = 10, max = 500, message = "El motivo debe tener entre 10 y 500 caracteres")
        String motivo
) {}
