package com.osen.sistema_reservas.core.payment.application.dtos;

public record CheckoutRequest(
        PaymentRequest payment, // token, amount, email
        ReservaForm reservaForm
        // aqui se agrega el otro objeto necesario para completar la compra
) {
}
