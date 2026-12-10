package com.osen.sistema_reservas.auth.infraestructure.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Datos del perfil que el propio usuario puede cambiar. El correo y el DNI no se editan desde aquí. */
public record UpdateProfileRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ ]+$", message = "El nombre solo puede contener letras")
        String nombre,

        @Pattern(regexp = "^[a-zA-ZáéíóúÁÉÍÓÚñÑ ]*$", message = "El apellido solo puede contener letras")
        String apellido,

        @Pattern(regexp = "^(9\\d{8})?$", message = "El número debe tener 9 dígitos y empezar con 9")
        String telefono
) {
}
