package com.osen.sistema_reservas.auth;

import com.osen.sistema_reservas.auth.application.services.PasswordResetService;
import com.osen.sistema_reservas.auth.domain.model.PasswordResetToken;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.out.PasswordResetTokenRepository;
import com.osen.sistema_reservas.auth.domain.port.out.ResetPasswordNotifier;
import com.osen.sistema_reservas.auth.domain.port.out.UserRepository;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PasswordResetService - recuperación de clave")
class PasswordResetServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private ResetPasswordNotifier notifier;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private PasswordResetService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(userRepository, tokenRepository, encoder, notifier, "http://app.test/");
        user = new User();
        user.setId(1L);
        user.setEmail("a@t.com");
        user.setNombre("Ana");
        user.setPassword(encoder.encode("vieja-clave"));
    }

    @Test
    @DisplayName("Correo inexistente: no envía nada ni falla (no revela si existe)")
    void unknownEmailDoesNothing() {
        when(userRepository.findByEmail("x@t.com")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.solicitar("x@t.com"));

        verifyNoInteractions(notifier);
        verify(tokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("Correo válido: guarda solo el hash y envía el enlace con el token")
    void knownEmailStoresHashAndSendsLink() {
        when(userRepository.findByEmail("a@t.com")).thenReturn(Optional.of(user));
        when(tokenRepository.existsByUserIdAndCreadoEnAfter(eq(1L), any())).thenReturn(false);

        service.solicitar("a@t.com");

        ArgumentCaptor<PasswordResetToken> guardado = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(guardado.capture());
        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(notifier).enviarEnlace(eq("a@t.com"), eq("Ana"), enlace.capture(), anyInt());

        assertTrue(enlace.getValue().startsWith("http://app.test/auth/reset-password?token="));
        String token = enlace.getValue().substring(enlace.getValue().indexOf("token=") + 6);
        assertNotEquals(token, guardado.getValue().getTokenHash(), "no debe guardarse el token en claro");
        assertEquals(64, guardado.getValue().getTokenHash().length());
    }

    @Test
    @DisplayName("Segunda solicitud dentro del minuto se ignora")
    void cooldownIgnoresRapidRequests() {
        when(userRepository.findByEmail("a@t.com")).thenReturn(Optional.of(user));
        when(tokenRepository.existsByUserIdAndCreadoEnAfter(eq(1L), any())).thenReturn(true);

        service.solicitar("a@t.com");

        verifyNoInteractions(notifier);
        verify(tokenRepository, never()).save(any());
    }

    private String solicitarYObtenerToken() {
        when(userRepository.findByEmail("a@t.com")).thenReturn(Optional.of(user));
        service.solicitar("a@t.com");
        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(notifier).enviarEnlace(any(), any(), enlace.capture(), anyInt());
        return enlace.getValue().substring(enlace.getValue().indexOf("token=") + 6);
    }

    @Test
    @DisplayName("Token válido: cambia la clave y queda usado")
    void validTokenChangesPassword() {
        String token = solicitarYObtenerToken();
        ArgumentCaptor<PasswordResetToken> guardado = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(guardado.capture());
        when(tokenRepository.findByTokenHashWithUser(guardado.getValue().getTokenHash()))
                .thenReturn(Optional.of(guardado.getValue()));

        service.restablecer(token, "nueva-clave-123");

        assertTrue(encoder.matches("nueva-clave-123", user.getPassword()));
        assertNotNull(guardado.getValue().getUsadoEn());
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("Token usado o vencido es rechazado")
    void usedOrExpiredTokenRejected() {
        String token = solicitarYObtenerToken();
        ArgumentCaptor<PasswordResetToken> guardado = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(guardado.capture());
        PasswordResetToken registro = guardado.getValue();
        when(tokenRepository.findByTokenHashWithUser(registro.getTokenHash())).thenReturn(Optional.of(registro));

        registro.setUsadoEn(LocalDateTime.now());
        BusinessException usado = assertThrows(BusinessException.class, () -> service.restablecer(token, "nueva-clave-123"));
        assertEquals("TOKEN_RESET_INVALIDO", usado.getErrorCode());

        PasswordResetToken vencido = new PasswordResetToken(user, registro.getTokenHash(),
                LocalDateTime.now().minusHours(2), LocalDateTime.now().minusHours(1));
        when(tokenRepository.findByTokenHashWithUser(registro.getTokenHash())).thenReturn(Optional.of(vencido));
        assertThrows(BusinessException.class, () -> service.restablecer(token, "nueva-clave-123"));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Token desconocido es rechazado")
    void unknownTokenRejected() {
        when(tokenRepository.findByTokenHashWithUser(anyString())).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.restablecer("basura", "nueva-clave-123"));
    }
}
