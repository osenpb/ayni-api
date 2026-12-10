package com.osen.sistema_reservas.core.habitacion.domain.port.out;

import com.osen.sistema_reservas.core.habitacion.domain.model.Habitacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface HabitacionRepository extends JpaRepository<Habitacion, Long> {

    @Query("SELECT h FROM Habitacion h JOIN FETCH h.tipoHabitacion JOIN FETCH h.hotel WHERE h.hotel.id = :hotelId")
    List<Habitacion> findByHotelIdWithRelations(@Param("hotelId") Long hotelId);

    @Query("SELECT h FROM Habitacion h JOIN FETCH h.hotel WHERE h.id IN :ids")
    List<Habitacion> findByIdInWithRelations(@Param("ids") List<Long> ids);

    List<Habitacion> findByHotelId(Long hotelId);
    List<Habitacion> findByIdIn(List<Long> ids);

    @Query("SELECT h FROM Habitacion h JOIN FETCH h.tipoHabitacion JOIN FETCH h.hotel WHERE h.hotel.id = :hotelId AND h.estado = 'DISPONIBLE'")
    List<Habitacion> findDisponiblesByHotelId(@Param("hotelId") Long hotelId);

    // Solapamiento semiabierto [inicio, fin): el día de salida de una reserva es el de entrada de otra.
    // Las reservas CANCELADAS no bloquean la habitación.
    @Query("SELECT COUNT(h) FROM Habitacion h WHERE h.hotel.id = :hotelId AND h.estado = 'DISPONIBLE' AND h.id NOT IN (" +
            "SELECT dr.habitacion.id FROM DetalleReserva dr WHERE dr.reserva.estado <> 'CANCELADA' " +
            "AND dr.reserva.fechaInicio < :fin AND dr.reserva.fechaFin > :inicio)")
    int contarDisponibles(@Param("hotelId") Long hotelId,
                          @Param("inicio") LocalDate inicio,
                          @Param("fin") LocalDate fin);

    @Query("SELECT COUNT(dr) FROM DetalleReserva dr " +
            "WHERE dr.habitacion.id = :habitacionId " +
            "AND dr.reserva.estado <> 'CANCELADA' " +
            "AND (:excluirReservaId IS NULL OR dr.reserva.id <> :excluirReservaId) " +
            "AND dr.reserva.fechaInicio < :fin " +
            "AND dr.reserva.fechaFin > :inicio")
    int contarReservasPorHabitacionYFechas(
            @Param("habitacionId") Long habitacionId,
            @Param("inicio") LocalDate inicio,
            @Param("fin") LocalDate fin,
            @Param("excluirReservaId") Long excluirReservaId
    );

    /** Bloquea las filas para serializar reservas concurrentes sobre las mismas habitaciones. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM Habitacion h WHERE h.id IN :ids")
    List<Habitacion> findByIdInForUpdate(@Param("ids") List<Long> ids);

    /** Rangos [inicio, fin) ocupados de cada habitación reservable del hotel dentro de una ventana. */
    @Query("SELECT dr.habitacion.id, dr.reserva.fechaInicio, dr.reserva.fechaFin FROM DetalleReserva dr " +
            "WHERE dr.habitacion.hotel.id = :hotelId AND dr.habitacion.estado = 'DISPONIBLE' " +
            "AND dr.reserva.estado <> 'CANCELADA' " +
            "AND dr.reserva.fechaInicio < :hasta AND dr.reserva.fechaFin > :desde " +
            "ORDER BY dr.habitacion.id, dr.reserva.fechaInicio")
    List<Object[]> ocupacionPorHotel(@Param("hotelId") Long hotelId,
                                     @Param("desde") LocalDate desde,
                                     @Param("hasta") LocalDate hasta);

    @Query("SELECT COUNT(dr) FROM DetalleReserva dr WHERE dr.habitacion.id = :habitacionId")
    long contarDetallesPorHabitacion(@Param("habitacionId") Long habitacionId);
}
