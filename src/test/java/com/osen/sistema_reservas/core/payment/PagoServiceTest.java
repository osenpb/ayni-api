package com.osen.sistema_reservas.core.payment;

import com.mercadopago.resources.payment.Payment;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.core.payment.application.service.CheckoutApiRequest;
import com.osen.sistema_reservas.core.payment.application.service.MercadoPagoService;
import com.osen.sistema_reservas.core.payment.application.service.PagoService;
import com.osen.sistema_reservas.core.reserva.application.service.ReservaService;
import com.osen.sistema_reservas.core.reserva.domain.model.EstadoReserva;
import com.osen.sistema_reservas.core.reserva.domain.model.Reserva;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import com.osen.sistema_reservas.shared.helpers.exceptions.ForbiddenException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PagoService - confirmación de reservas")
class PagoServiceTest {

    @Mock private MercadoPagoService mercadoPagoService;
    @Mock private ReservaService reservaService;
    @InjectMocks private PagoService pagoService;

    private User dueno;
    private Reserva reserva;

    @BeforeEach
    void setUp() {
        dueno = new User();
        dueno.setId(1L);
        dueno.setEmail("a@t.com");
        reserva = new Reserva();
        reserva.setId(10L);
        reserva.setUser(dueno);
        reserva.setEstado(EstadoReserva.PENDIENTE);
        reserva.setTotal(new BigDecimal("300.00"));
    }

    private Payment pago(String status, String monto) {
        Payment p = mock(Payment.class);
        lenient().when(p.getId()).thenReturn(99L);
        lenient().when(p.getStatus()).thenReturn(status);
        lenient().when(p.getTransactionAmount()).thenReturn(new BigDecimal(monto));
        lenient().when(p.getExternalReference()).thenReturn("10");
        return p;
    }

    private CheckoutApiRequest request() {
        return new CheckoutApiRequest(10L, "tok", "visa", 1, null, "DNI", "12345678");
    }

    @Test
    @DisplayName("Un pago aprobado con el monto correcto confirma la reserva")
    void approvedWithMatchingAmountConfirms() {
        when(reservaService.buscarPorId(10L)).thenReturn(reserva);
        Payment pg = pago("approved", "300.00");
        when(mercadoPagoService.crearPagoCheckoutApi(any(), any(), any())).thenReturn(pg);

        pagoService.pagar(request(), "key", dueno);

        verify(reservaService).confirmarPago(10L, 99L);
    }

    @Test
    @DisplayName("Un pago aprobado con monto distinto NO confirma")
    void approvedWithWrongAmountDoesNotConfirm() {
        when(reservaService.buscarPorId(10L)).thenReturn(reserva);
        Payment pg = pago("approved", "1.00");
        when(mercadoPagoService.crearPagoCheckoutApi(any(), any(), any())).thenReturn(pg);

        pagoService.pagar(request(), "key", dueno);

        verify(reservaService, never()).confirmarPago(anyLong(), anyLong());
    }

    @Test
    @DisplayName("Un pago rechazado o pendiente NO confirma")
    void notApprovedDoesNotConfirm() {
        when(reservaService.buscarPorId(10L)).thenReturn(reserva);
        Payment pg = pago("rejected", "300.00");
        when(mercadoPagoService.crearPagoCheckoutApi(any(), any(), any())).thenReturn(pg);

        pagoService.pagar(request(), "key", dueno);

        verify(reservaService, never()).confirmarPago(anyLong(), anyLong());
    }

    @Test
    @DisplayName("No se puede pagar la reserva de otro usuario")
    void cannotPayOthersReservation() {
        User otro = new User();
        otro.setId(2L);
        when(reservaService.buscarPorId(10L)).thenReturn(reserva);

        assertThrows(ForbiddenException.class, () -> pagoService.pagar(request(), "key", otro));
        verifyNoInteractions(mercadoPagoService);
    }

    @Test
    @DisplayName("No se puede pagar una reserva que ya no está pendiente")
    void cannotPayNonPending() {
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        when(reservaService.buscarPorId(10L)).thenReturn(reserva);

        BusinessException ex = assertThrows(BusinessException.class, () -> pagoService.pagar(request(), "key", dueno));
        assertEquals("ESTADO_INVALIDO", ex.getErrorCode());
    }

    @Test
    @DisplayName("Webhook repetido sobre una reserva ya confirmada es idempotente")
    void duplicateWebhookIsIdempotent() {
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        Payment pg = pago("approved", "300.00");
        when(mercadoPagoService.obtenerPago(99L)).thenReturn(pg);
        when(reservaService.buscarPorId(10L)).thenReturn(reserva);

        pagoService.procesarNotificacion(Map.of("data", Map.of("id", "99")));

        verify(reservaService, never()).confirmarPago(anyLong(), anyLong());
    }

    @Test
    @DisplayName("Webhook aprobado confirma una reserva pendiente")
    void webhookConfirmsPending() {
        Payment pg = pago("approved", "300.00");
        when(mercadoPagoService.obtenerPago(99L)).thenReturn(pg);
        when(reservaService.buscarPorId(10L)).thenReturn(reserva);

        pagoService.procesarNotificacion(Map.of("data", Map.of("id", 99)));

        verify(reservaService).confirmarPago(10L, 99L);
    }
}
