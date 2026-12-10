package com.osen.sistema_reservas.shared.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Hibernate (ddl-auto=update) solo crea los CHECK al crear una tabla nueva. Este inicializador agrega,
 * de forma idempotente, los que falten en bases ya existentes. Si hay filas que los violan, avisa en el log
 * y sigue: hay que corregir esos datos y reiniciar.
 */
@Component
public class SchemaConstraintsInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaConstraintsInitializer.class);

    private record Check(String tabla, String nombre, String condicion) {}

    private static final List<Check> CHECKS = List.of(
            new Check("reserva", "chk_reserva_fechas", "fecha_fin > fecha_inicio"),
            new Check("reserva", "chk_reserva_total", "total >= 0"),
            new Check("habitacion", "chk_habitacion_precio", "precio > 0"),
            new Check("detalle_reserva", "chk_detalle_precio", "precio_noche >= 0")
    );

    private final JdbcTemplate jdbc;

    public SchemaConstraintsInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (Check c : CHECKS) {
            try {
                Integer existe = jdbc.queryForObject(
                        "SELECT COUNT(*) FROM information_schema.table_constraints "
                                + "WHERE constraint_schema = DATABASE() AND table_name = ? "
                                + "AND constraint_name = ? AND constraint_type = 'CHECK'",
                        Integer.class, c.tabla(), c.nombre());
                if (existe != null && existe == 0) {
                    jdbc.execute("ALTER TABLE " + c.tabla() + " ADD CONSTRAINT " + c.nombre()
                            + " CHECK (" + c.condicion() + ")");
                    log.info("CHECK {} agregado a {}", c.nombre(), c.tabla());
                }
            } catch (DataAccessException e) {
                log.warn("No se pudo agregar el CHECK {} a {} (¿datos existentes que lo violan?): {}",
                        c.nombre(), c.tabla(), e.getMostSpecificCause().getMessage());
            }
        }
    }
}
