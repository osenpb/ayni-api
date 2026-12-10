package com.osen.sistema_reservas.core.reserva.domain.port.out;

import com.osen.sistema_reservas.core.reserva.domain.model.Reserva;

/** Avisa al huésped de cambios en su reserva. */
public interface ReservaNotifier {
    void reservaCanceladaPorHotel(Reserva reserva);
}
