package com.osen.sistema_reservas.auth.infraestructure.controllers;


import com.osen.sistema_reservas.auth.application.mappers.AuthMapper;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.in.AuthService;
import com.osen.sistema_reservas.auth.domain.port.in.UserService;
import com.osen.sistema_reservas.auth.application.services.PasswordResetService;
import com.osen.sistema_reservas.auth.application.services.AccountService;
import com.osen.sistema_reservas.auth.infraestructure.dtos.AuthResponse;
import com.osen.sistema_reservas.auth.infraestructure.dtos.ChangePasswordRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.UpdateProfileRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.ForgotPasswordRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.ResetPasswordRequest;
import com.osen.sistema_reservas.shared.helpers.dtos.MessageResponse;
import com.osen.sistema_reservas.auth.infraestructure.dtos.LoginRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.RegisterRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.UserResponse;
import com.osen.sistema_reservas.shared.helpers.exceptions.EntityNotFoundException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController
@RequestMapping("/auth")
public class AuthController {

    private final Logger log = LoggerFactory.getLogger(AuthController.class);


    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final PasswordResetService passwordResetService;
    private final AccountService accountService;

    public AuthController(AuthService authService, AuthenticationManager authenticationManager, UserService userService, PasswordResetService passwordResetService, AccountService accountService) {
        this.passwordResetService = passwordResetService;
        this.accountService = accountService;
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.userService = userService;
    }


    @PostMapping("/register")
    public ResponseEntity<AuthResponse> createUser(@RequestBody @Valid RegisterRequest createUserDto) {
        // 1. Crear el usuario
        authService.createUser(createUserDto);

        // 2. Hacer login automático para obtener token
        LoginRequest loginRequest = new LoginRequest(createUserDto.email(), createUserDto.password());
        Map<String, String> token = authService.login(loginRequest);

        // 3. Obtener usuario creado
        User user = userService.findByEmail(createUserDto.email()).orElseThrow();
        UserResponse userResponseDTO = AuthMapper.toDto(user);

        // 4. Devolver AuthResponse con token (igual que login)
        AuthResponse authResponse = new AuthResponse(userResponseDTO, token.get("access-token"));
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody @Valid LoginRequest loginRequestDTO) {

        try{
            final Map<String, String> token = authService.login(loginRequestDTO);
            User user = userService.findByEmail(loginRequestDTO.email()).orElseThrow();
            UserResponse userResponseDTO= AuthMapper.toDto(user);

            AuthResponse authResponseDTO = new AuthResponse(userResponseDTO, token.get("access-token"));
            return ResponseEntity.ok(authResponseDTO);

        } catch (BadCredentialsException e) {
            throw new BadCredentialsException("No existe el usuario {}", e);
        }
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> olvideMiClave(@RequestBody @Valid ForgotPasswordRequest request) {
        passwordResetService.solicitar(request.email());
        // Misma respuesta exista o no la cuenta, para no revelar qué correos están registrados.
        return ResponseEntity.ok(MessageResponse.of(
                "Si el correo está registrado, te enviamos un enlace para restablecer tu contraseña."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<MessageResponse> restablecerClave(@RequestBody @Valid ResetPasswordRequest request) {
        passwordResetService.restablecer(request.token(), request.password());
        return ResponseEntity.ok(MessageResponse.of("Contraseña actualizada. Ya puedes iniciar sesión."));
    }

    @PutMapping("/me")
    public ResponseEntity<UserResponse> actualizarPerfil(@AuthenticationPrincipal User user,
                                                         @RequestBody @Valid UpdateProfileRequest request) {
        return ResponseEntity.ok(AuthMapper.toDto(accountService.actualizarPerfil(user.getId(), request)));
    }

    @PostMapping("/change-password")
    public ResponseEntity<MessageResponse> cambiarPassword(@AuthenticationPrincipal User user,
                                                           @RequestBody @Valid ChangePasswordRequest request) {
        accountService.cambiarPassword(user.getId(), request.currentPassword(), request.newPassword());
        return ResponseEntity.ok(MessageResponse.of("Contraseña actualizada."));
    }

    @GetMapping("/saludo")
    public ResponseEntity<?> saludo() {
        return ResponseEntity.ok("hola");
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(@AuthenticationPrincipal User user) {


            User myUser = userService.findByEmail(user.getEmail())
                    .orElseThrow(() -> new EntityNotFoundException("User not found with user" + user.getEmail() ));

            UserResponse userResponse = AuthMapper.toDto(user);
            return ResponseEntity.ok(userResponse);

    }

}

// La otra alternativa es trabajarlo con cookies:
//            ResponseCookie cookie = ResponseCookie.from("access-token", tokens.get("access-token"))
//                    .httpOnly(true)
//                    .secure(true)
//                    .sameSite("Strict")
//                    .path("/")
//                    .maxAge(60*60)
//                    .build();