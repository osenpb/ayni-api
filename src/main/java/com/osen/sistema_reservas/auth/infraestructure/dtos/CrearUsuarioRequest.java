package com.osen.sistema_reservas.auth.infraestructure.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CrearUsuarioRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 60) String nombre,
        @Size(max = 60) String apellido,
        @NotBlank(message = "El email es requerido") @Email(message = "Debe ingresar un correo válido") String email,
        @NotBlank(message = "La contraseña es requerida")
        @Size(min = 10, max = 100, message = "La contraseña debe tener al menos 10 caracteres") String password,
        @NotBlank(message = "El rol es requerido") String rol
) {
    /** Evita que la contraseña aparezca si el objeto se imprime en un log. */
    @Override
    public String toString() {
        return "CrearUsuarioRequest[email=" + email + ", rol=" + rol + "]";
    }
}
