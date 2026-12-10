package com.osen.sistema_reservas.core.payment.infrastructure.web;

import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.core.payment.application.service.CheckoutApiRequest;
import com.osen.sistema_reservas.core.payment.application.service.PagoService;
import com.osen.sistema_reservas.core.payment.application.service.PagoService.ResultadoPago;
import com.osen.sistema_reservas.shared.helpers.dtos.MessageResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/public/payments")
public class MercadoPagoController {

    private final PagoService pagoService;

    public MercadoPagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @PostMapping("/checkout-api")
    public ResponseEntity<ResultadoPago> pagarCheckoutApi(
            @RequestBody CheckoutApiRequest request,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(pagoService.pagar(request, idempotencyKey, user));
    }

    @PostMapping("/webhook")
    public ResponseEntity<MessageResponse> webhook(@RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(MessageResponse.of(pagoService.procesarNotificacion(body)));
    }
}
