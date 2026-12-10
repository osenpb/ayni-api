package com.osen.sistema_reservas.auth.infraestructure.controllers;

import com.osen.sistema_reservas.auth.application.services.UsuarioAdminService;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.infraestructure.dtos.CambiarEstadoRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.CambiarRolRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.CrearUsuarioRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.UsuarioAdminResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Solo SUPERADMIN (ver SecurityConfig). El visitante no accede ni siquiera de lectura. */
@RestController
@RequestMapping("/admin/usuarios")
public class UsuarioAdminController {

    private final UsuarioAdminService service;

    public UsuarioAdminController(UsuarioAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioAdminResponse> listar() {
        return service.listar();
    }

    @GetMapping("/roles")
    public List<String> roles() {
        return UsuarioAdminService.ROLES_ASIGNABLES;
    }

    @PostMapping
    public ResponseEntity<UsuarioAdminResponse> crear(@RequestBody @Valid CrearUsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request));
    }

    @PatchMapping("/{id}/rol")
    public UsuarioAdminResponse cambiarRol(@PathVariable Long id, @RequestBody @Valid CambiarRolRequest request,
                                           @AuthenticationPrincipal User actor) {
        return service.cambiarRol(id, request.rol(), actor);
    }

    @PatchMapping("/{id}/activo")
    public UsuarioAdminResponse cambiarEstado(@PathVariable Long id, @RequestBody @Valid CambiarEstadoRequest request,
                                              @AuthenticationPrincipal User actor) {
        return service.cambiarEstado(id, request.activo(), actor);
    }
}
