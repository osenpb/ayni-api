package com.osen.sistema_reservas.shared;

import com.osen.sistema_reservas.auth.domain.model.Role;
import com.osen.sistema_reservas.auth.domain.model.Roles;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.shared.helpers.privacy.DatosPersonales;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DatosPersonalesTest {

    private static User conRol(String rol) {
        User u = new User();
        u.setRole(new Role(1L, rol));
        return u;
    }

    @Test
    void ocultaSoloParaElVisitante() {
        assertTrue(DatosPersonales.debeOcultar(conRol(Roles.VISITANTE)));
        assertFalse(DatosPersonales.debeOcultar(conRol(Roles.SUPERADMIN)));
        assertFalse(DatosPersonales.debeOcultar(conRol(Roles.USER)));
        assertFalse(DatosPersonales.debeOcultar(null));
    }

    @Test
    void enmascaraEmailYNumeros() {
        assertEquals("j***@mail.com", DatosPersonales.email("juan.perez@mail.com"));
        assertEquals("****5678", DatosPersonales.numero("12345678"));
        assertEquals("****", DatosPersonales.numero("123"));
        assertNull(DatosPersonales.email(null));
    }
}
