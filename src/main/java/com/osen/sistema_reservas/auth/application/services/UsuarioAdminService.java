package com.osen.sistema_reservas.auth.application.services;

import com.osen.sistema_reservas.auth.domain.model.Role;
import com.osen.sistema_reservas.auth.domain.model.Roles;
import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.auth.domain.port.out.RoleRepository;
import com.osen.sistema_reservas.auth.domain.port.out.UserRepository;
import com.osen.sistema_reservas.auth.infraestructure.dtos.CrearUsuarioRequest;
import com.osen.sistema_reservas.auth.infraestructure.dtos.UsuarioAdminResponse;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import com.osen.sistema_reservas.shared.helpers.exceptions.ConflictException;
import com.osen.sistema_reservas.shared.helpers.exceptions.EntityNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestión de usuarios y roles, exclusiva del superadmin. */
@Service
public class UsuarioAdminService {

    /** Roles que se pueden asignar desde el panel. */
    public static final List<String> ROLES_ASIGNABLES = List.of(Roles.SUPERADMIN, Roles.VISITANTE, Roles.USER);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    public UsuarioAdminService(UserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listar() {
        return users.findAllByOrderByIdAsc().stream().map(UsuarioAdminService::aRespuesta).toList();
    }

    @Transactional
    public UsuarioAdminResponse crear(CrearUsuarioRequest req) {
        String email = req.email().strip().toLowerCase();
        if (users.findByEmail(email).isPresent()) {
            throw new ConflictException("Ya existe una cuenta con ese correo", "EMAIL_DUPLICADO");
        }
        User u = new User();
        u.setUsername(email);
        u.setEmail(email);
        u.setNombre(req.nombre().strip());
        u.setApellido(req.apellido() == null ? null : req.apellido().strip());
        u.setPassword(encoder.encode(req.password()));
        u.setRole(rolAsignable(req.rol()));
        u.setActivo(true);
        return aRespuesta(users.save(u));
    }

    @Transactional
    public UsuarioAdminResponse cambiarRol(Long id, String nuevoRol, User actor) {
        User u = buscar(id);
        noSobreMiMismo(u, actor, "Tu propio rol no se puede cambiar desde aquí");
        Role rol = rolAsignable(nuevoRol);
        if (esSuperadminActivo(u) && !Roles.SUPERADMIN.equals(rol.getRolename())) {
            exigirOtroSuperadmin();
        }
        u.setRole(rol);
        return aRespuesta(users.save(u));
    }

    @Transactional
    public UsuarioAdminResponse cambiarEstado(Long id, boolean activo, User actor) {
        User u = buscar(id);
        noSobreMiMismo(u, actor, "No puedes desactivar tu propia cuenta");
        if (!activo && esSuperadminActivo(u)) {
            exigirOtroSuperadmin();
        }
        u.setActivo(activo);
        return aRespuesta(users.save(u));
    }

    // ----------------------------------------------------------------------------------------------------

    private User buscar(Long id) {
        return users.findById(id).orElseThrow(() -> new EntityNotFoundException("Usuario " + id));
    }

    private Role rolAsignable(String nombre) {
        if (nombre == null || !ROLES_ASIGNABLES.contains(nombre)) {
            throw new BusinessException("Rol no permitido: " + nombre, "ROL_INVALIDO");
        }
        return roles.findByRolename(nombre).orElseThrow(() -> new EntityNotFoundException("Rol " + nombre));
    }

    private static void noSobreMiMismo(User objetivo, User actor, String mensaje) {
        if (actor != null && objetivo.getId().equals(actor.getId())) {
            throw new BusinessException(mensaje, "ACCION_SOBRE_UNO_MISMO");
        }
    }

    private static boolean esSuperadminActivo(User u) {
        return u.getRole() != null && Roles.SUPERADMIN.equals(u.getRole().getRolename()) && u.isEnabled();
    }

    /** Siempre debe quedar al menos un superadmin activo; se llama antes de quitarle el rol o la cuenta a uno. */
    private void exigirOtroSuperadmin() {
        if (users.countByRole_RolenameAndActivoTrue(Roles.SUPERADMIN) <= 1) {
            throw new BusinessException("Debe quedar al menos un superadmin activo", "ULTIMO_SUPERADMIN");
        }
    }

    private static UsuarioAdminResponse aRespuesta(User u) {
        return new UsuarioAdminResponse(u.getId(), u.getNombre(), u.getApellido(), u.getEmail(),
                u.getRole() != null ? u.getRole().getRolename() : null, u.isEnabled(), u.getFechaCreacion());
    }
}
