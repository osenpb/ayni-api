package com.osen.sistema_reservas.core.payment.application.dtos;

import com.osen.sistema_reservas.core.reserva.application.dtos.ReservaRequest;

public record ReservaForm(
            Long hotelId,
            ReservaRequest reservaRequest,
            Long userId

) {
}
