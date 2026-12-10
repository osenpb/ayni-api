package com.osen.sistema_reservas.shared.helpers.privacy;

import com.osen.sistema_reservas.auth.domain.model.Roles;
import com.osen.sistema_reservas.auth.domain.model.User;

/** Oculta datos personales de huéspedes cuando quien consulta es el visitante de la demo. */
public final class DatosPersonales {

    private DatosPersonales() {}

    public static boolean debeOcultar(User consultante) {
        return consultante != null && consultante.getRole() != null
                && Roles.VISITANTE.equals(consultante.getRole().getRolename());
    }

    /** juan.perez@mail.com → j***@mail.com */
    public static String email(String email) {
        if (email == null || email.isBlank()) return email;
        int at = email.indexOf('@');
        if (at < 1) return "***";
        return email.charAt(0) + "***" + email.substring(at);
    }

    /** 12345678 → ****5678 (deja solo los 4 últimos). */
    public static String numero(String valor) {
        if (valor == null || valor.isBlank()) return valor;
        String v = valor.strip();
        return v.length() <= 4 ? "****" : "*".repeat(v.length() - 4) + v.substring(v.length() - 4);
    }

    public static String texto(String valor) {
        return valor == null || valor.isBlank() ? valor : "(oculto en la demo)";
    }
}
