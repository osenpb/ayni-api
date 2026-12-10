package com.osen.sistema_reservas.core.reserva.domain.port.out;

import com.osen.sistema_reservas.core.reserva.domain.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @Query("SELECT DISTINCT r FROM Reserva r JOIN FETCH r.user JOIN FETCH r.hotel h JOIN FETCH h.departamento LEFT JOIN FETCH r.detalles d LEFT JOIN FETCH d.habitacion ORDER BY r.fechaReserva DESC")
    List<Reserva> findAllWithRelations();

    /** Reservas que nunca se pagaron y llevan creadas desde antes del límite. */
    List<Reserva> findByEstadoAndCreadaEnBefore(com.osen.sistema_reservas.core.reserva.domain.model.EstadoReserva estado,
                                                java.time.LocalDateTime limite);

    @Query("SELECT DISTINCT r FROM Reserva r JOIN FETCH r.user u JOIN FETCH r.hotel h JOIN FETCH h.departamento LEFT JOIN FETCH r.detalles d LEFT JOIN FETCH d.habitacion WHERE u.dni = :dni ORDER BY r.fechaReserva DESC")
    List<Reserva> findByUsuarioDniWithRelations(@Param("dni") String dni);

    @Query("SELECT DISTINCT r FROM Reserva r JOIN FETCH r.user JOIN FETCH r.hotel h JOIN FETCH h.departamento LEFT JOIN FETCH r.detalles d LEFT JOIN FETCH d.habitacion WHERE r.user.id = :userId ORDER BY r.fechaReserva DESC")
    List<Reserva> findByUsuarioIdWithRelations(@Param("userId") Long userId);

    @Query("SELECT DISTINCT r FROM Reserva r JOIN FETCH r.user JOIN FETCH r.hotel h JOIN FETCH h.departamento LEFT JOIN FETCH r.detalles d LEFT JOIN FETCH d.habitacion WHERE r.user.id = :userId AND r.fechaInicio >= COALESCE(:fechaInicio, r.fechaInicio) AND r.fechaFin <= COALESCE(:fechaFin, r.fechaFin) ORDER BY r.fechaReserva DESC")
    List<Reserva> findByUsuarioIdAndFechas(@Param("userId") Long userId,
                                           @Param("fechaInicio") LocalDate fechaInicio,
                                           @Param("fechaFin") LocalDate fechaFin);

    @Query("SELECT DISTINCT r FROM Reserva r JOIN FETCH r.user JOIN FETCH r.hotel h JOIN FETCH h.departamento LEFT JOIN FETCH r.detalles d LEFT JOIN FETCH d.habitacion hab LEFT JOIN FETCH hab.tipoHabitacion WHERE r.id = :id")
    Optional<Reserva> findByIdWithRelations(@Param("id") Long id);

    @Query("SELECT r FROM Reserva r WHERE r.fechaInicio <= :fechaFin AND r.fechaFin >= :fechaInicio")
    List<Reserva> findReservasEnRango(@Param("fechaInicio") LocalDate fechaInicio,
                                      @Param("fechaFin") LocalDate fechaFin);

    boolean existsByHotelId(Long hotelId);

    List<Reserva> findByFechaReservaBetween(LocalDate inicio, LocalDate fin);

    @Query("SELECT r.estado, COUNT(r) FROM Reserva r GROUP BY r.estado")
    List<Object[]> countGroupByEstado();

    @Query("SELECT SUM(r.total) FROM Reserva r WHERE r.estado = 'CONFIRMADA'")
    BigDecimal sumIngresosTotales();

    @Query("""
            SELECT YEAR(r.fechaReserva), MONTH(r.fechaReserva), COUNT(r)
            FROM Reserva r
            WHERE r.fechaReserva >= :desde
            GROUP BY YEAR(r.fechaReserva), MONTH(r.fechaReserva)
            """)
    List<Object[]> countGroupByMes(@Param("desde") LocalDate desde);

    @Query("""
            SELECT YEAR(r.fechaReserva), MONTH(r.fechaReserva), COALESCE(SUM(r.total), 0.0)
            FROM Reserva r
            WHERE r.estado = 'CONFIRMADA' AND r.fechaReserva >= :desde
            GROUP BY YEAR(r.fechaReserva), MONTH(r.fechaReserva)
            """)
    List<Object[]> sumIngresosGroupByMes(@Param("desde") LocalDate desde);

    @Query("""
            SELECT r.hotel.nombre, COUNT(r)
            FROM Reserva r
            WHERE r.hotel IS NOT NULL
            GROUP BY r.hotel.nombre
            ORDER BY COUNT(r) DESC
            LIMIT 5
            """)
    List<Object[]> findTop5HotelesByReservas();

    @Query("""
            SELECT DISTINCT r FROM Reserva r
            JOIN FETCH r.user
            JOIN FETCH r.hotel
            WHERE r.fechaReserva IS NOT NULL
            ORDER BY r.fechaReserva DESC
            LIMIT 5
            """)
    List<Reserva> findTop5RecentWithRelations();
}
