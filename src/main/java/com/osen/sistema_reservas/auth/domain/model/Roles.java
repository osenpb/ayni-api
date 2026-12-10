package com.osen.sistema_reservas.auth.domain.model;

/** Nombres de rol. En Spring Security se usan con el prefijo ROLE_ (hasRole("SUPERADMIN")). */
public final class Roles {
    /** Gestiona todo, incluidos usuarios y roles. Solo lo conoce el dueño del sistema. */
    public static final String SUPERADMIN = "SUPERADMIN";
    /** Huésped normal. */
    public static final String USER = "USER";
    /** Cuenta de demostración: ve el panel admin pero no puede modificar nada. */
    public static final String VISITANTE = "VISITANTE";

    private Roles() {}
}
