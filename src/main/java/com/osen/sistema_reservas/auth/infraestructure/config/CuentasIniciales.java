package com.osen.sistema_reservas.auth.infraestructure.config;

import com.osen.sistema_reservas.auth.domain.model.Role;
import com.osen.sistema_reservas.auth.domain.model.Roles;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.out.RoleRepository;
import com.osen.sistema_reservas.auth.domain.port.out.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deja listas las cuentas de sistema al arrancar:
 * <ul>
 *   <li>Roles SUPERADMIN, USER y VISITANTE (renombra el antiguo ADMIN).</li>
 *   <li>El superadmin, a partir de SUPERADMIN_EMAIL / SUPERADMIN_PASSWORD. Nunca se sobrescribe una cuenta existente
 *       y la clave real no vive en el repositorio.</li>
 *   <li>La cuenta pública de visitante (solo lectura en el panel).</li>
 * </ul>
 */
@Component
public class CuentasIniciales implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CuentasIniciales.class);
    public static final String EMAIL_VISITANTE = "visitante@ayni.demo";
    private static final String EMAIL_ADMIN_HISTORICO = "admin@hotel.com";

    private final RoleRepository roles;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String superEmail;
    private final String superPassword;
    private final boolean visitanteActivo;
    private final String visitantePassword;

    public CuentasIniciales(RoleRepository roles, UserRepository users, PasswordEncoder encoder,
                            @Value("${app.bootstrap.superadmin-email:}") String superEmail,
                            @Value("${app.bootstrap.superadmin-password:}") String superPassword,
                            @Value("${app.demo.visitante-activo:true}") boolean visitanteActivo,
                            @Value("${app.demo.visitante-password:Visitante2026}") String visitantePassword) {
        this.roles = roles;
        this.users = users;
        this.encoder = encoder;
        this.superEmail = superEmail.strip();
        this.superPassword = superPassword;
        this.visitanteActivo = visitanteActivo;
        this.visitantePassword = visitantePassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        roles.findByRolename("ADMIN").ifPresent(r -> {
            if (roles.findByRolename(Roles.SUPERADMIN).isEmpty()) {
                r.setRolename(Roles.SUPERADMIN);
                roles.save(r);
            }
        });
        Role superRole = asegurarRol(Roles.SUPERADMIN);
        asegurarRol(Roles.USER);
        Role visitanteRole = asegurarRol(Roles.VISITANTE);

        if (!superEmail.isEmpty() && !superPassword.isBlank()) {
            if (users.findByEmail(superEmail).isEmpty()) {
                users.save(nuevo("Superadmin", superEmail, superPassword, superRole, "Administrador"));
                log.info("Cuenta superadmin creada para {}", superEmail);
            }
            // La cuenta de ejemplo antigua tenía una clave pública: se desactiva en cuanto hay un superadmin real.
            if (!EMAIL_ADMIN_HISTORICO.equalsIgnoreCase(superEmail)) {
                users.findByEmail(EMAIL_ADMIN_HISTORICO).ifPresent(u -> {
                    if (Boolean.TRUE.equals(u.getActivo())) {
                        u.setActivo(false);
                        users.save(u);
                        log.warn("Cuenta histórica {} desactivada", EMAIL_ADMIN_HISTORICO);
                    }
                });
            }
        } else {
            log.warn("SUPERADMIN_EMAIL / SUPERADMIN_PASSWORD no configurados: no se creó ningún superadmin.");
        }

        if (visitanteActivo && users.findByEmail(EMAIL_VISITANTE).isEmpty()) {
            users.save(nuevo("Visitante", EMAIL_VISITANTE, visitantePassword, visitanteRole, "Visitante"));
            log.info("Cuenta de visitante creada ({})", EMAIL_VISITANTE);
        }
    }

    private Role asegurarRol(String nombre) {
        return roles.findByRolename(nombre).orElseGet(() -> roles.save(new Role(null, nombre)));
    }

    private User nuevo(String username, String email, String password, Role rol, String nombre) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPassword(encoder.encode(password));
        u.setRole(rol);
        u.setNombre(nombre);
        u.setActivo(true);
        return u;
    }
}
