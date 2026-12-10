package com.osen.sistema_reservas.auth.infraestructure.config;


import com.osen.sistema_reservas.auth.domain.model.Roles;
import com.osen.sistema_reservas.auth.infraestructure.filters.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.http.HttpMethod;


@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, CorsConfigurationSource corsConfigurationSource) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.corsConfigurationSource = corsConfigurationSource;
    }


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // El visitante puede consultar su sesión pero no cambiar su perfil ni su clave.
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .requestMatchers("/api/auth/me", "/api/auth/change-password")
                                .hasAnyRole(Roles.SUPERADMIN, Roles.USER)
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/public/departamentos/**").permitAll()
                        .requestMatchers("/api/public/hoteles/**").permitAll()
                        .requestMatchers("/api/public/habitaciones/**").permitAll()
                        .requestMatchers("/api/public/contacto/**").permitAll()
                        // Usuarios y roles: solo el superadmin, ni siquiera lectura para el visitante.
                        .requestMatchers("/api/admin/usuarios/**", "/api/admin/usuarios").hasRole(Roles.SUPERADMIN)
                        // Panel admin: el visitante solo lee; escribir es del superadmin.
                        .requestMatchers(HttpMethod.GET, "/api/admin/**").hasAnyRole(Roles.SUPERADMIN, Roles.VISITANTE)
                        .requestMatchers("/api/admin/**").hasRole(Roles.SUPERADMIN)
                        // El visitante tampoco crea ni modifica reservas como huésped.
                        .requestMatchers(HttpMethod.GET, "/api/public/reservas/**").authenticated()
                        .requestMatchers("/api/public/reservas/**", "/api/public/reservas")
                                .hasAnyRole(Roles.SUPERADMIN, Roles.USER)
                        // Mercado Pago
                        .requestMatchers(HttpMethod.POST, "/api/public/payments/webhook").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/public/payments/checkout-api")
                                .hasAnyRole(Roles.SUPERADMIN, Roles.USER)
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Sesión inválida o expirada\"}");
                        })
                        .accessDeniedHandler((request, response, e) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"status\":403,\"error\":\"Forbidden\",\"message\":\"No tiene permiso para esta operación\"}");
                        })
                ).addFilterBefore(jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

}
