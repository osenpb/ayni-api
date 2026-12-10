package com.osen.sistema_reservas.core.habitacion.application.dtos;

import java.time.LocalDate;
import java.util.List;

/**
 * Ocupación de un hotel en una ventana de fechas. Cada rango es semiabierto [inicio, fin): el día de salida
 * de una reserva queda libre para la entrada de otra. Solo se listan habitaciones reservables.
 */
public record OcupacionHotelResponse(
        Long hotelId,
        LocalDate desde,
        LocalDate hasta,
        List<HabitacionOcupacion> habitaciones
) {
    public record HabitacionOcupacion(Long habitacionId, List<Rango> ocupado) {}

    public record Rango(LocalDate inicio, LocalDate fin) {}
}
