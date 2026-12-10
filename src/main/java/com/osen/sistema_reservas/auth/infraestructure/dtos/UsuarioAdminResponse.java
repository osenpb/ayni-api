package com.osen.sistema_reservas.auth.infraestructure.dtos;

import java.time.LocalDateTime;

/** Vista de un usuario para el superadmin. Nunca incluye la contraseña ni su hash. */
public record UsuarioAdminResponse(
        Long id,
        String nombre,
        String apellido,
        String email,
        String rol,
        boolean activo,
        LocalDateTime fechaCreacion
) {}
