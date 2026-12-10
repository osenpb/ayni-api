package com.osen.sistema_reservas.core.reserva.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Cancela las reservas pendientes que no se pagaron a tiempo, para no bloquear habitaciones. */
@Component
public class ReservaExpiracionJob {

    private static final Logger log = LoggerFactory.getLogger(ReservaExpiracionJob.class);

    private final ReservaService reservaService;
    private final long minutosParaPagar;

    public ReservaExpiracionJob(ReservaService reservaService,
                                @Value("${app.reservas.minutos-para-pagar:30}") long minutosParaPagar) {
        this.reservaService = reservaService;
        this.minutosParaPagar = minutosParaPagar;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void caducarPendientes() {
        int n = reservaService.caducarPendientesSinPago(LocalDateTime.now().minusMinutes(minutosParaPagar));
        if (n > 0) {
            log.info("{} reserva(s) pendiente(s) caducadas por falta de pago", n);
        }
    }
}
