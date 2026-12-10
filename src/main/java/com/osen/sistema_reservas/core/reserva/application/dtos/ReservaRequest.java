package com.osen.sistema_reservas.core.reserva.application.dtos;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record ReservaRequest(
        @NotNull(message = "La fecha de inicio es requerida")
        LocalDate fechaInicio,

        @NotNull(message = "La fecha de fin es requerida")
        LocalDate fechaFin,

        @NotEmpty(message = "Debe seleccionar al menos una habitación")
        List<Long> habitacionesIds
) {
}
