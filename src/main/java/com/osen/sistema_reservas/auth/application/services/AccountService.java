package com.osen.sistema_reservas.auth.application.services;

import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.out.UserRepository;
import com.osen.sistema_reservas.auth.infraestructure.dtos.UpdateProfileRequest;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import com.osen.sistema_reservas.shared.helpers.exceptions.EntityNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestión de la propia cuenta: perfil y contraseña. */
@Service
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User actualizarPerfil(Long userId, UpdateProfileRequest request) {
        User user = cargar(userId);
        user.setNombre(request.nombre().strip());
        user.setApellido(request.apellido() == null ? null : request.apellido().strip());
        user.setTelefono(request.telefono() == null || request.telefono().isBlank() ? null : request.telefono().strip());
        return userRepository.save(user);
    }

    @Transactional
    public void cambiarPassword(Long userId, String passwordActual, String passwordNueva) {
        User user = cargar(userId);
        if (!passwordEncoder.matches(passwordActual, user.getPassword())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }
        if (passwordEncoder.matches(passwordNueva, user.getPassword())) {
            throw new BusinessException("La nueva contraseña debe ser distinta a la actual");
        }
        user.setPassword(passwordEncoder.encode(passwordNueva));
        userRepository.save(user);
    }

    private User cargar(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuario " + userId));
    }
}
