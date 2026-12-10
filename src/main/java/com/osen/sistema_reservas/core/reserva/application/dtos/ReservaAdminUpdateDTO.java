package com.osen.sistema_reservas.core.reserva.application.dtos;

import com.osen.sistema_reservas.core.reserva.domain.model.EstadoReserva;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record ReservaAdminUpdateDTO(
        @NotNull(message = "La fecha de inicio es requerida")
        LocalDate fechaInicio,

        @NotNull(message = "La fecha de fin es requerida")
        LocalDate fechaFin,

        @NotNull(message = "El estado es requerido")
        EstadoReserva estado,

        @NotNull(message = "El hotel es requerido")
        @Positive(message = "El ID del hotel debe ser positivo")
        Long hotelId,

        @NotEmpty(message = "Debe seleccionar al menos una habitación")
        List<Long> habitaciones,

        /** Obligatorio al pasar la reserva a CANCELADA: se le explica al huésped. */
        @Size(max = 500, message = "El motivo no puede superar 500 caracteres")
        String motivo
) {}
