package com.osen.sistema_reservas.core.payment.application.service;

import com.mercadopago.resources.payment.Payment;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.core.reserva.application.service.ReservaService;
import com.osen.sistema_reservas.core.reserva.domain.model.EstadoReserva;
import com.osen.sistema_reservas.core.reserva.domain.model.Reserva;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import com.osen.sistema_reservas.shared.helpers.exceptions.ForbiddenException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

/**
 * Reglas de negocio del pago: quién puede pagar, cuándo se confirma una reserva y con qué evidencia.
 * La reserva solo pasa a CONFIRMADA con un pago aprobado en Mercado Pago cuyo monto coincide con el total.
 */
@Service
public class PagoService {

    private static final Logger log = LoggerFactory.getLogger(PagoService.class);

    public record ResultadoPago(Long paymentId, String status, String statusDetail, String idempotencyKey) {}

    private final MercadoPagoService mercadoPagoService;
    private final ReservaService reservaService;

    public PagoService(MercadoPagoService mercadoPagoService, ReservaService reservaService) {
        this.mercadoPagoService = mercadoPagoService;
        this.reservaService = reservaService;
    }

    public ResultadoPago pagar(CheckoutApiRequest request, String idempotencyKey, User user) {
        if (request == null || request.reservaId() == null) {
            throw new BusinessException("reservaId es obligatorio", "VALIDATION_ERROR");
        }

        Reserva reserva = reservaService.buscarPorId(request.reservaId());
        validarPropietario(reserva, user);

        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new BusinessException("Solo se puede pagar una reserva en estado PENDIENTE", "ESTADO_INVALIDO");
        }

        String idemKey = (idempotencyKey == null || idempotencyKey.isBlank())
                ? UUID.randomUUID().toString()
                : idempotencyKey;

        Payment payment = mercadoPagoService.crearPagoCheckoutApi(reserva, conEmailDelUsuario(request, user), idemKey);

        if ("approved".equalsIgnoreCase(payment.getStatus())) {
            confirmarSiCorresponde(reserva, payment);
        }

        return new ResultadoPago(payment.getId(), payment.getStatus(), payment.getStatusDetail(), idemKey);
    }

    /** Procesa una notificación de Mercado Pago. Es idempotente porque MP reintenta las entregas. */
    public String procesarNotificacion(Map<String, Object> body) {
        Long paymentId = extraerPaymentId(body);
        if (paymentId == null) {
            return "Webhook recibido sin payment_id";
        }

        Payment payment = mercadoPagoService.obtenerPago(paymentId);
        if (!"approved".equalsIgnoreCase(payment.getStatus())) {
            return "Pago no aprobado, estado: " + payment.getStatus();
        }

        String externalReference = payment.getExternalReference();
        if (externalReference == null || externalReference.isBlank()) {
            throw new BusinessException("El pago no contiene external_reference", "MP_EXTERNAL_REFERENCE_MISSING");
        }

        Long reservaId;
        try {
            reservaId = Long.parseLong(externalReference.trim());
        } catch (NumberFormatException e) {
            log.warn("Webhook con external_reference no numérico: {}", externalReference);
            return "external_reference inválido";
        }

        confirmarSiCorresponde(reservaService.buscarPorId(reservaId), payment);
        return "Pago procesado para la reserva " + reservaId;
    }

    /** Confirma solo si la reserva sigue PENDIENTE y el monto pagado coincide con su total. */
    void confirmarSiCorresponde(Reserva reserva, Payment payment) {
        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            return;
        }
        if (payment.getTransactionAmount() == null
                || payment.getTransactionAmount().compareTo(reserva.getTotal()) != 0) {
            log.error("Monto del pago {} ({}) no coincide con el total de la reserva {} ({}). No se confirma.",
                    payment.getId(), payment.getTransactionAmount(), reserva.getId(), reserva.getTotal());
            return;
        }
        reservaService.confirmarPago(reserva.getId(), payment.getId());
    }

    private void validarPropietario(Reserva reserva, User user) {
        if (reserva.getUser() == null || user == null || !reserva.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("No tiene permiso sobre esta reserva");
        }
    }

    private CheckoutApiRequest conEmailDelUsuario(CheckoutApiRequest request, User user) {
        String email = request.email();
        if ((email == null || email.isBlank()) && user != null) {
            email = user.getEmail();
        }
        return new CheckoutApiRequest(request.reservaId(), request.token(), request.paymentMethodId(),
                request.installments(), email, request.docType(), request.docNumber());
    }

    private Long extraerPaymentId(Map<String, Object> body) {
        if (body == null || !(body.get("data") instanceof Map<?, ?> data) || data.get("id") == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(data.get("id")));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
