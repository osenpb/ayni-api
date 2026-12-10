package com.osen.sistema_reservas.core.hotel.application.service;

import com.osen.sistema_reservas.core.departamento.domain.model.Departamento;
import com.osen.sistema_reservas.core.departamento.application.service.DepartamentoService;
import com.osen.sistema_reservas.core.habitacion.application.dtos.HabitacionResponse;
import com.osen.sistema_reservas.core.habitacion.domain.model.Habitacion;
import com.osen.sistema_reservas.core.habitacion.application.service.HabitacionService;
import com.osen.sistema_reservas.core.hotel.application.dtos.HotelRequest;
import com.osen.sistema_reservas.core.hotel.application.dtos.HotelResponse;
import com.osen.sistema_reservas.core.hotel.domain.model.Hotel;
import com.osen.sistema_reservas.core.hotel.domain.port.out.HotelRepository;
import com.osen.sistema_reservas.core.reserva.domain.port.out.ReservaRepository;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import com.osen.sistema_reservas.core.tipoHabitacion.domain.model.TipoHabitacion;
import com.osen.sistema_reservas.core.tipoHabitacion.application.service.TipoHabitacionService;
import com.osen.sistema_reservas.shared.helpers.exceptions.EntityNotFoundException;
import com.osen.sistema_reservas.shared.helpers.exceptions.ValidationException;
import com.osen.sistema_reservas.core.hotel.application.mappers.HotelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class HotelService {

    private final HotelRepository hotelRepository;
    private final DepartamentoService departamentoService;
    private final TipoHabitacionService tipoHabitacionService;
    private final HabitacionService habitacionService;
    private final ReservaRepository reservaRepository;

    public HotelService(HotelRepository hotelRepository, DepartamentoService departamentoService, TipoHabitacionService tipoHabitacionService, HabitacionService habitacionService, ReservaRepository reservaRepository) {
        this.reservaRepository = reservaRepository;
        this.hotelRepository = hotelRepository;
        this.departamentoService = departamentoService;
        this.tipoHabitacionService = tipoHabitacionService;
        this.habitacionService = habitacionService;
    }

    // ==================== CONSULTAS ====================

    @Transactional(readOnly = true)
    @Cacheable(value = "hoteles", key = "'all'")
    public List<HotelResponse> listarHoteles() {
        return hotelRepository.findAllWithRelations().stream()
                .map(HotelMapper::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Hotel> listarTodos() {
        return hotelRepository.findAllWithRelations();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "hoteles", key = "'dep_' + #departamentoId")
    public List<HotelResponse> listarPorDepartamentoId(Long departamentoId) {
        return hotelRepository.findByDepartamentoIdWithRelations(departamentoId).stream()
                .map(HotelMapper::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Hotel buscarPorId(Long id) {
        return hotelRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new EntityNotFoundException("Hotel con ID " + id));
    }

    @Transactional(readOnly = true)
    public HotelResponse buscarPorIdResponse(Long id) {
        return HotelMapper.toDTO(buscarPorId(id));
    }

    // ==================== OPERACIONES CRUD ====================

    @Transactional
    @CacheEvict(value = "hoteles", allEntries = true)
    public Hotel guardar(HotelRequest hotelRequest) {
        validarHotelRequest(hotelRequest);
        Departamento departamento = departamentoService.buscarPorId(hotelRequest.departamentoId());

        Hotel hotel = new Hotel();
        hotel.setNombre(hotelRequest.nombre());
        hotel.setDireccion(hotelRequest.direccion());
        hotel.setDepartamento(departamento);
        hotel.setImagenUrl(hotelRequest.imagenUrl());
        hotel.setLatitud(hotelRequest.latitud());
        hotel.setLongitud(hotelRequest.longitud());
        hotel.setHabitaciones(new java.util.ArrayList<>());
        if (hotelRequest.habitaciones() != null) {
            sincronizarHabitaciones(hotel, hotelRequest);
        }

        return hotelRepository.save(hotel);
    }

    @Transactional
    @CacheEvict(value = "hoteles", allEntries = true)
    public HotelResponse guardarResponse(HotelRequest hotelRequest) {
        return HotelMapper.toDTO(guardar(hotelRequest));
    }

    @Transactional
    @CacheEvict(value = "hoteles", allEntries = true)
    public Hotel actualizar(Long id, HotelRequest hotelRequest) {
        validarHotelRequest(hotelRequest);

        Hotel hotel = buscarPorId(id);
        Departamento departamento = departamentoService.buscarPorId(hotelRequest.departamentoId());

        hotel.setNombre(hotelRequest.nombre());
        hotel.setDireccion(hotelRequest.direccion());
        hotel.setDepartamento(departamento);

        hotel.setLatitud(hotelRequest.latitud());
        hotel.setLongitud(hotelRequest.longitud());

        if (hotelRequest.imagenUrl() != null) {
            hotel.setImagenUrl(hotelRequest.imagenUrl());
        }

        if (hotelRequest.habitaciones() != null && !hotelRequest.habitaciones().isEmpty()) {
            sincronizarHabitaciones(hotel, hotelRequest);
        }

        return hotelRepository.save(hotel);
    }

    @Transactional
    @CacheEvict(value = "hoteles", allEntries = true)
    public HotelResponse actualizarResponse(Long id, HotelRequest hotelRequest) {
        return HotelMapper.toDTO(actualizar(id, hotelRequest));
    }

    @Transactional
    @CacheEvict(value = "hoteles", allEntries = true)
    public void eliminar(Long id) {
        if (!hotelRepository.existsById(id)) {
            throw new EntityNotFoundException("Hotel con ID " + id);
        }
        if (reservaRepository.existsByHotelId(id)) {
            throw new BusinessException(
                    "No se puede eliminar un hotel que tiene reservas registradas",
                    "HOTEL_CON_RESERVAS");
        }
        hotelRepository.deleteById(id);
    }

    // ==================== HABITACIONES DISPONIBLES ====================

    @Transactional(readOnly = true)
    public List<HabitacionResponse> obtenerHabitacionesDisponibles(
            Long hotelId, LocalDate fechaInicio, LocalDate fechaFin) {

        List<Habitacion> habitaciones = habitacionService.buscarDisponiblesPorHotelId(hotelId);

        return habitaciones.stream()
                .filter(h -> habitacionService.estaDisponible(h.getId(), fechaInicio, fechaFin))
                .map(h -> new HabitacionResponse(
                        h.getId(), h.getNumero(), h.getEstado(), h.getPrecio(),
                        h.getTipoHabitacion(),
                        h.getHotel() != null ? h.getHotel().getId() : null
                ))
                .toList();
    }

    // ==================== MÉTODOS PRIVADOS ====================

    private void validarHotelRequest(HotelRequest request) {
        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new ValidationException("nombre", "El nombre del hotel es requerido");
        }
        if (request.departamentoId() == null) {
            throw new ValidationException("departamentoId", "El departamento es requerido");
        }
    }

    /**
     * Sincroniza las habitaciones por número: actualiza las existentes, crea las nuevas y
     * elimina las que ya no vienen, salvo que tengan reservas (no se pierde historial).
     */
    private void sincronizarHabitaciones(Hotel hotel, HotelRequest hotelRequest) {
        if (hotel.getHabitaciones() == null) {
            hotel.setHabitaciones(new java.util.ArrayList<>());
        }
        java.util.Map<String, Habitacion> existentes = new java.util.HashMap<>();
        for (Habitacion h : hotel.getHabitaciones()) {
            existentes.put(h.getNumero(), h);
        }

        java.util.Set<String> numerosNuevos = new java.util.HashSet<>();
        for (var habReq : hotelRequest.habitaciones()) {
            if (!numerosNuevos.add(habReq.numero())) {
                throw new ValidationException("habitaciones", "Número de habitación repetido: " + habReq.numero());
            }
            Habitacion hab = existentes.get(habReq.numero());
            if (hab == null) {
                hab = new Habitacion();
                hab.setHotel(hotel);
                hab.setNumero(habReq.numero());
                hotel.getHabitaciones().add(hab);
            }
            hab.setEstado(habReq.estado());
            hab.setPrecio(habReq.precio());
            TipoHabitacion tipo = tipoHabitacionService.buscarPorId(habReq.tipoHabitacionId());
            hab.setTipoHabitacion(tipo);
        }

        for (Habitacion h : existentes.values()) {
            if (!numerosNuevos.contains(h.getNumero())) {
                if (h.getId() != null && habitacionService.tieneReservas(h.getId())) {
                    throw new BusinessException(
                            "No se puede quitar la habitación " + h.getNumero() + " porque tiene reservas. Márquela como no disponible.",
                            "HABITACION_CON_RESERVAS");
                }
                hotel.getHabitaciones().remove(h);
            }
        }
    }
}
