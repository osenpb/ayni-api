package com.osen.sistema_reservas.core.reserva.infrastructure.web;

import com.osen.sistema_reservas.core.reserva.application.dtos.CancelarReservaRequest;
import com.osen.sistema_reservas.core.reserva.application.dtos.ReservaAdminUpdateDTO;
import com.osen.sistema_reservas.core.reserva.application.dtos.ReservaListResponse;
import com.osen.sistema_reservas.core.reserva.domain.model.Reserva;
import com.osen.sistema_reservas.core.reserva.application.service.ReservaService;
import com.osen.sistema_reservas.shared.helpers.dtos.MessageResponse;
import com.osen.sistema_reservas.core.reserva.application.mappers.ReservaMapper;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.shared.helpers.privacy.DatosPersonales;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/reservas")
public class ReservaAdminController {

    private final ReservaService reservaService;

    public ReservaAdminController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public ResponseEntity<List<ReservaListResponse>> listar(
            @RequestParam(required = false) String dni,
            @AuthenticationPrincipal User consultante) {

        List<ReservaListResponse> reservas = (dni != null && !dni.isBlank())
                ? reservaService.buscarReservasPorDniClienteResponse(dni)
                : reservaService.listarResponse();
        return ResponseEntity.ok(reservas.stream().map(r -> ocultarSiCorresponde(r, consultante)).toList());
    }

    private static ReservaListResponse ocultarSiCorresponde(ReservaListResponse r, User consultante) {
        if (!DatosPersonales.debeOcultar(consultante) || r.usuario() == null) return r;
        var u = r.usuario();
        var oculto = new ReservaListResponse.UsuarioSimple(u.id(), u.nombre(), u.apellido(),
                DatosPersonales.email(u.email()), DatosPersonales.numero(u.telefono()), DatosPersonales.numero(u.dni()));
        return new ReservaListResponse(r.id(), r.fechaReserva(), r.fechaInicio(), r.fechaFin(), r.total(), r.estado(),
                r.motivoCancelacion(), r.canceladaPorHotel(), r.hotel(), oculto, r.detalles());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservaListResponse> obtener(@PathVariable Long id, @AuthenticationPrincipal User consultante) {
        Reserva reserva = reservaService.buscarPorId(id);
        return ResponseEntity.ok(ocultarSiCorresponde(ReservaMapper.toListResponse(reserva), consultante));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReservaListResponse> actualizar(
            @PathVariable Long id,
            @RequestBody @Valid ReservaAdminUpdateDTO dto) {

        Reserva reservaActualizada = reservaService.actualizarReservaAdmin(id, dto);
        return ResponseEntity.ok(ReservaMapper.toListResponse(reservaActualizada));
    }

    /** Cancela la reserva con un motivo que se le comunica al huésped. */
    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> cancelar(
            @PathVariable Long id,
            @RequestBody @Valid CancelarReservaRequest request) {
        reservaService.cancelarPorHotel(id, request.motivo());
        return ResponseEntity.ok(MessageResponse.of("Reserva cancelada y huésped notificado"));
    }
}
