package com.osen.sistema_reservas.core.habitacion.application.service;

import com.osen.sistema_reservas.core.habitacion.domain.model.Habitacion;
import com.osen.sistema_reservas.core.habitacion.domain.port.out.HabitacionRepository;
import com.osen.sistema_reservas.shared.helpers.exceptions.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class HabitacionService {

    private final HabitacionRepository habitacionRepository;

    public HabitacionService(HabitacionRepository habitacionRepository) {
        this.habitacionRepository = habitacionRepository;
    }

    public long contarTodas() {
        return habitacionRepository.count();
    }

    public Habitacion buscarPorId(Long id) {
        return habitacionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Habitacion " + id));
    }

    public Optional<Habitacion> buscarPorIdOptional(Long id) {
        return habitacionRepository.findById(id);
    }

    /** Debe llamarse dentro de una transacción: toma un lock de escritura sobre las habitaciones. */
    public List<Habitacion> buscarPorIds(List<Long> ids) {
        return habitacionRepository.findByIdInForUpdate(ids);
    }

    public boolean tieneReservas(Long habitacionId) {
        return habitacionRepository.contarDetallesPorHabitacion(habitacionId) > 0;
    }

    public List<Habitacion> buscarPorHotelId(Long hotelId) {
        return habitacionRepository.findByHotelId(hotelId);
    }

    public List<Habitacion> buscarDisponiblesPorHotelId(Long hotelId) {
        return habitacionRepository.findDisponiblesByHotelId(hotelId);
    }

    public void eliminarPorId(Long id) {
        if (!habitacionRepository.existsById(id)) {
            throw new EntityNotFoundException("Habitacion " + id);
        }
        habitacionRepository.deleteById(id);
    }

    public int obtenerCantidadDisponible(Long hotelId, LocalDate inicio, LocalDate fin) {
        return habitacionRepository.contarDisponibles(hotelId, inicio, fin);
    }

    public boolean estaDisponible(Long habitacionId, LocalDate inicio, LocalDate fin) {
        return estaDisponible(habitacionId, inicio, fin, null);
    }

    /** Igual que la anterior, ignorando una reserva (la que se está editando). */
    public boolean estaDisponible(Long habitacionId, LocalDate inicio, LocalDate fin, Long excluirReservaId) {
        int conflictos = habitacionRepository
                .contarReservasPorHabitacionYFechas(habitacionId, inicio, fin, excluirReservaId);
        return conflictos == 0;
    }
}
