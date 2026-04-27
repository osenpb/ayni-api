package com.osen.sistema_reservas.core.payment.infrastructure.web;


import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.in.UserService;
import com.osen.sistema_reservas.core.payment.application.dtos.CheckoutRequest;
import com.osen.sistema_reservas.core.payment.application.dtos.ReservaForm;
import com.osen.sistema_reservas.core.payment.application.service.PaymentService;
import com.osen.sistema_reservas.core.reserva.application.service.ReservaService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/public/payment")
public class MercadoPagoController {

    private final PaymentService paymentService;
    private final ReservaService reservaService;
    private final UserService userService;

    private final Logger log = LoggerFactory.getLogger(MercadoPagoController.class);

    public MercadoPagoController(
            PaymentService paymentService,
            ReservaService reservaService,
            UserService userService
    ) {
        this.paymentService = paymentService;
        this.reservaService = reservaService;
        this.userService = userService;
    }


    @PostMapping
    public ResponseEntity<?> checkout(@RequestBody CheckoutRequest checkoutRequest, @AuthenticationPrincipal User user) {

        try {
            User userFound = userService.findById(user.getId());

            Payment payment = paymentService.createPayment(checkoutRequest.payment());

            if (!payment.getStatus().equals("approved")) {
                return ResponseEntity.badRequest().body("Payment not approved");
            }

            ReservaForm reservaFormFilled = new ReservaForm(
                    checkoutRequest.reservaForm().hotelId(),
                    checkoutRequest.reservaForm().reservaRequest(),
                    userFound.getId());

            reservaService.reservarHabitaciones(reservaFormFilled.hotelId(), reservaFormFilled.reservaRequest(), user.getId());
            return ResponseEntity.ok().build();

        } catch (MPException | MPApiException e) {
            log.error("Payment error: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Unexpected error: " + e.getMessage());
        }

        }
    }


