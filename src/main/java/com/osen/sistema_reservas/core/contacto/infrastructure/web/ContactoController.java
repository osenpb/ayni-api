package com.osen.sistema_reservas.core.contacto.infrastructure.web;

import com.osen.sistema_reservas.core.contacto.application.dtos.ContactoRequest;
import com.osen.sistema_reservas.core.contacto.domain.model.MensajeContacto;
import com.osen.sistema_reservas.core.contacto.domain.port.out.MensajeContactoRepository;
import com.osen.sistema_reservas.shared.helpers.dtos.MessageResponse;
import com.osen.sistema_reservas.shared.helpers.privacy.DatosPersonales;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
public class ContactoController {

    public record MensajeContactoResponse(Long id, String nombre, String email, String telefono,
                                          String asunto, String mensaje, LocalDateTime fechaCreacion, boolean leido) {}

    private final MensajeContactoRepository repository;

    public ContactoController(MensajeContactoRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/public/contacto")
    public ResponseEntity<MessageResponse> enviar(@RequestBody @Valid ContactoRequest request) {
        MensajeContacto m = new MensajeContacto();
        m.setNombre(request.nombre().strip());
        m.setEmail(request.email().strip());
        m.setTelefono(request.telefono());
        m.setAsunto(request.asunto());
        m.setMensaje(request.mensaje().strip());
        repository.save(m);
        return ResponseEntity.status(HttpStatus.CREATED).body(MessageResponse.of("Mensaje recibido. Le responderemos pronto."));
    }

    @PatchMapping("/admin/contactos/{id}/leido")
    public ResponseEntity<MessageResponse> marcarLeido(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean leido) {
        MensajeContacto m = repository.findById(id)
                .orElseThrow(() -> new com.osen.sistema_reservas.shared.helpers.exceptions.EntityNotFoundException("Mensaje " + id));
        m.setLeido(leido);
        repository.save(m);
        return ResponseEntity.ok(MessageResponse.of(leido ? "Marcado como leído" : "Marcado como no leído"));
    }

    @GetMapping("/admin/contactos")
    public ResponseEntity<List<MensajeContactoResponse>> listar(
            @org.springframework.security.core.annotation.AuthenticationPrincipal com.osen.sistema_reservas.auth.domain.model.User consultante) {
        boolean ocultar = DatosPersonales.debeOcultar(consultante);
        return ResponseEntity.ok(repository.findAllByOrderByFechaCreacionDesc().stream()
                .map(m -> new MensajeContactoResponse(m.getId(),
                        ocultar ? DatosPersonales.texto(m.getNombre()) : m.getNombre(),
                        ocultar ? DatosPersonales.email(m.getEmail()) : m.getEmail(),
                        ocultar ? DatosPersonales.numero(m.getTelefono()) : m.getTelefono(),
                        m.getAsunto(),
                        ocultar ? DatosPersonales.texto(m.getMensaje()) : m.getMensaje(),
                        m.getFechaCreacion(), m.isLeido()))
                .toList());
    }
}
