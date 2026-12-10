package com.osen.sistema_reservas.auth.infraestructure.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequest(
        @NotBlank(message = "El email es requerido")
        @Email(message = "Debe ingresar un correo válido")
        String email
) {}
