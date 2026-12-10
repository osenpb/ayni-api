package com.osen.sistema_reservas.auth;

import com.osen.sistema_reservas.auth.application.services.UsuarioAdminService;
import com.osen.sistema_reservas.auth.domain.model.Role;
import com.osen.sistema_reservas.auth.domain.model.Roles;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.out.RoleRepository;
import com.osen.sistema_reservas.auth.domain.port.out.UserRepository;
import com.osen.sistema_reservas.auth.infraestructure.dtos.CrearUsuarioRequest;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import com.osen.sistema_reservas.shared.helpers.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioAdminServiceTest {

    @Mock UserRepository users;
    @Mock RoleRepository roles;
    @Mock PasswordEncoder encoder;
    UsuarioAdminService service;

    @BeforeEach
    void setUp() {
        service = new UsuarioAdminService(users, roles, encoder);
    }

    private static User usuario(long id, String rol, boolean activo) {
        User u = new User();
        u.setId(id);
        u.setEmail("u" + id + "@x.com");
        u.setNombre("U" + id);
        u.setRole(new Role(1L, rol));
        u.setActivo(activo);
        return u;
    }

    @Test
    void noPuedeCambiarSuPropioRol() {
        User yo = usuario(1, Roles.SUPERADMIN, true);
        when(users.findById(1L)).thenReturn(Optional.of(yo));
        assertThrows(BusinessException.class, () -> service.cambiarRol(1L, Roles.USER, yo));
        verify(users, never()).save(any());
    }

    @Test
    void noPuedeDesactivarseASiMismo() {
        User yo = usuario(1, Roles.SUPERADMIN, true);
        when(users.findById(1L)).thenReturn(Optional.of(yo));
        assertThrows(BusinessException.class, () -> service.cambiarEstado(1L, false, yo));
    }

    @Test
    void nuncaDejaSinSuperadminActivo() {
        User yo = usuario(1, Roles.SUPERADMIN, true);
        User otro = usuario(2, Roles.SUPERADMIN, true);
        when(users.findById(2L)).thenReturn(Optional.of(otro));
        when(users.countByRole_RolenameAndActivoTrue(Roles.SUPERADMIN)).thenReturn(1L);
        when(roles.findByRolename(Roles.USER)).thenReturn(Optional.of(new Role(2L, Roles.USER)));
        assertThrows(BusinessException.class, () -> service.cambiarRol(2L, Roles.USER, yo));
        assertThrows(BusinessException.class, () -> service.cambiarEstado(2L, false, yo));
    }

    @Test
    void permiteDegradarSiHayOtroSuperadmin() {
        User yo = usuario(1, Roles.SUPERADMIN, true);
        User otro = usuario(2, Roles.SUPERADMIN, true);
        when(users.findById(2L)).thenReturn(Optional.of(otro));
        when(users.countByRole_RolenameAndActivoTrue(Roles.SUPERADMIN)).thenReturn(2L);
        when(roles.findByRolename(Roles.VISITANTE)).thenReturn(Optional.of(new Role(3L, Roles.VISITANTE)));
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals(Roles.VISITANTE, service.cambiarRol(2L, Roles.VISITANTE, yo).rol());
    }

    @Test
    void rechazaRolesNoAsignables() {
        User yo = usuario(1, Roles.SUPERADMIN, true);
        User otro = usuario(2, Roles.USER, true);
        when(users.findById(2L)).thenReturn(Optional.of(otro));
        assertThrows(BusinessException.class, () -> service.cambiarRol(2L, "ADMINISTRADOR", yo));
    }

    @Test
    void crearRechazaCorreoDuplicado() {
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(usuario(9, Roles.USER, true)));
        assertThrows(ConflictException.class,
                () -> service.crear(new CrearUsuarioRequest("Ana", null, "A@B.com", "una-clave-larga", Roles.USER)));
    }

    @Test
    void crearGuardaLaClaveCifradaYNoLaDevuelve() {
        when(users.findByEmail("a@b.com")).thenReturn(Optional.empty());
        when(roles.findByRolename(Roles.VISITANTE)).thenReturn(Optional.of(new Role(3L, Roles.VISITANTE)));
        when(encoder.encode("una-clave-larga")).thenReturn("HASH");
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
        var res = service.crear(new CrearUsuarioRequest("Ana", null, "a@b.com", "una-clave-larga", Roles.VISITANTE));
        assertEquals("a@b.com", res.email());
        assertFalse(res.toString().contains("una-clave-larga") || res.toString().contains("HASH"));
    }
}
