package com.osen.sistema_reservas.auth;

import com.osen.sistema_reservas.auth.application.services.AccountService;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.out.UserRepository;
import com.osen.sistema_reservas.auth.infraestructure.dtos.UpdateProfileRequest;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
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
class AccountServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;

    AccountService service;
    User user;

    @BeforeEach
    void setUp() {
        service = new AccountService(userRepository, passwordEncoder);
        user = new User();
        user.setId(7L);
        user.setNombre("Ana");
        user.setPassword("hash-actual");
        lenient().when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        lenient().when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void cambiaLaClaveSiLaActualEsCorrecta() {
        when(passwordEncoder.matches("vieja123", "hash-actual")).thenReturn(true);
        when(passwordEncoder.matches("nueva1234", "hash-actual")).thenReturn(false);
        when(passwordEncoder.encode("nueva1234")).thenReturn("hash-nuevo");

        service.cambiarPassword(7L, "vieja123", "nueva1234");

        assertEquals("hash-nuevo", user.getPassword());
        verify(userRepository).save(user);
    }

    @Test
    void rechazaLaClaveActualIncorrecta() {
        when(passwordEncoder.matches("mala", "hash-actual")).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.cambiarPassword(7L, "mala", "nueva1234"));
        assertEquals("hash-actual", user.getPassword());
        verify(userRepository, never()).save(any());
    }

    @Test
    void rechazaUnaClaveNuevaIgualALaActual() {
        when(passwordEncoder.matches("vieja123", "hash-actual")).thenReturn(true);

        assertThrows(BusinessException.class, () -> service.cambiarPassword(7L, "vieja123", "vieja123"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void actualizaElPerfilSinTocarCorreoNiDni() {
        user.setEmail("ana@x.com");
        user.setDni("12345678");

        User r = service.actualizarPerfil(7L, new UpdateProfileRequest(" Ana María ", "Pérez ", ""));

        assertEquals("Ana María", r.getNombre());
        assertEquals("Pérez", r.getApellido());
        assertNull(r.getTelefono());
        assertEquals("ana@x.com", r.getEmail());
        assertEquals("12345678", r.getDni());
    }
}
