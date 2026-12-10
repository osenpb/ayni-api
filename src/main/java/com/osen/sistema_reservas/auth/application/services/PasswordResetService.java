package com.osen.sistema_reservas.auth.application.services;

import com.osen.sistema_reservas.auth.domain.model.PasswordResetToken;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.out.PasswordResetTokenRepository;
import com.osen.sistema_reservas.auth.domain.port.out.ResetPasswordNotifier;
import com.osen.sistema_reservas.auth.domain.port.out.UserRepository;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class PasswordResetService {

    static final int MINUTOS_VALIDEZ = 30;
    static final int SEGUNDOS_ENTRE_SOLICITUDES = 60;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ResetPasswordNotifier notifier;
    private final String frontendBaseUrl;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserRepository userRepository,
                                PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder,
                                ResetPasswordNotifier notifier,
                                @Value("${app.frontend.base-url:http://localhost:4200}") String frontendBaseUrl) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.notifier = notifier;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    /**
     * Genera y envía el enlace. No revela si el correo existe (el controller responde siempre igual) y limita
     * a una solicitud por minuto y cuenta.
     */
    @Transactional
    public void solicitar(String email) {
        LocalDateTime ahora = LocalDateTime.now();
        userRepository.findByEmail(email.strip()).ifPresent(user -> {
            if (!Boolean.FALSE.equals(user.getActivo())
                    && !tokenRepository.existsByUserIdAndCreadoEnAfter(user.getId(), ahora.minusSeconds(SEGUNDOS_ENTRE_SOLICITUDES))) {
                tokenRepository.invalidarPendientes(user.getId(), ahora);

                String token = generarToken();
                tokenRepository.save(new PasswordResetToken(user, hash(token), ahora, ahora.plusMinutes(MINUTOS_VALIDEZ)));

                String enlace = frontendBaseUrl + "/auth/reset-password?token=" + token;
                notifier.enviarEnlace(user.getEmail(), user.getNombre(), enlace, MINUTOS_VALIDEZ);
            }
        });
    }

    @Transactional
    public void restablecer(String token, String nuevaPassword) {
        LocalDateTime ahora = LocalDateTime.now();
        PasswordResetToken registro = tokenRepository.findByTokenHashWithUser(hash(token))
                .filter(t -> t.estaVigente(ahora))
                .orElseThrow(() -> new BusinessException(
                        "El enlace no es válido o ya expiró. Solicita uno nuevo.", "TOKEN_RESET_INVALIDO"));

        User user = registro.getUser();
        user.setPassword(passwordEncoder.encode(nuevaPassword));
        userRepository.save(user);

        registro.setUsadoEn(ahora);
        tokenRepository.invalidarPendientes(user.getId(), ahora);
    }

    private String generarToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
