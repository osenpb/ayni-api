package com.osen.sistema_reservas.core.reserva.application.service;

import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.core.detalle_reserva.domain.model.DetalleReserva;
import com.osen.sistema_reservas.core.habitacion.domain.model.Habitacion;
import com.osen.sistema_reservas.core.habitacion.application.service.HabitacionService;
import com.osen.sistema_reservas.core.hotel.domain.model.Hotel;
import com.osen.sistema_reservas.core.hotel.application.service.HotelService;
import com.osen.sistema_reservas.core.reserva.application.dtos.ReservaAdminUpdateDTO;
import com.osen.sistema_reservas.core.reserva.application.dtos.ReservaListResponse;
import com.osen.sistema_reservas.core.reserva.application.dtos.ReservaRequest;
import com.osen.sistema_reservas.core.reserva.domain.model.EstadoReserva;
import com.osen.sistema_reservas.core.reserva.domain.model.Reserva;
import com.osen.sistema_reservas.core.reserva.domain.port.out.ReservaNotifier;
import com.osen.sistema_reservas.core.reserva.domain.port.out.ReservaRepository;
import com.osen.sistema_reservas.shared.helpers.exceptions.BusinessException;
import com.osen.sistema_reservas.shared.helpers.exceptions.ConflictException;
import com.osen.sistema_reservas.shared.helpers.exceptions.EntityNotFoundException;
import com.osen.sistema_reservas.shared.helpers.exceptions.ValidationException;
import com.osen.sistema_reservas.core.reserva.application.mappers.ReservaMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final HotelService hotelService;
    private final HabitacionService habitacionService;
    private final ReservaNotifier notifier;

    public ReservaService(ReservaRepository reservaRepository, HotelService hotelService,
                          HabitacionService habitacionService, ReservaNotifier notifier) {
        this.reservaRepository = reservaRepository;
        this.hotelService = hotelService;
        this.habitacionService = habitacionService;
        this.notifier = notifier;
    }

    @Transactional(readOnly = true)
    public List<ReservaListResponse> listarResponse() {
        return reservaRepository.findAllWithRelations().stream()
                .map(ReservaMapper::toListResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservaListResponse> buscarReservasPorDniClienteResponse(String dni) {
        return reservaRepository.findByUsuarioDniWithRelations(dni).stream()
                .map(ReservaMapper::toListResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Reserva> listarTodas() {
        return reservaRepository.findAllWithRelations();
    }

    @Transactional(readOnly = true)
    public Reserva buscarPorId(Long id) {
        return reservaRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new EntityNotFoundException("Reserva con ID:" + id));
    }

    @Transactional(readOnly = true)
    public List<Reserva> buscarReservasPorUsuarioIdYFechas(Long userId, LocalDate fechaInicio, LocalDate fechaFin) {
        return reservaRepository.findByUsuarioIdAndFechas(userId, fechaInicio, fechaFin);
    }

    // ==================== OPERACIONES CRUD ====================

    public Reserva guardar(Reserva reserva) {
        return reservaRepository.save(reserva);
    }

    /**
     * Cancela la reserva (no la borra): conserva el historial y libera las habitaciones.
     * El reembolso de una reserva ya pagada se gestiona fuera de este servicio.
     */
    @Transactional
    public Reserva cancelar(Long id) {
        Reserva reserva = buscarPorId(id);
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            return reserva;
        }
        reserva.setEstado(EstadoReserva.CANCELADA);
        reserva.setCanceladaPorHotel(false);
        return reservaRepository.save(reserva);
    }

    /**
     * Cancelación decidida por el hotel: exige un motivo, que queda en la reserva y se le comunica
     * al huésped por correo. Si ya estaba cancelada no vuelve a avisar.
     */
    @Transactional
    public Reserva cancelarPorHotel(Long id, String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new ValidationException("motivo", "Indica el motivo de la cancelación");
        }
        Reserva reserva = buscarPorId(id);
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            return reserva;
        }
        marcarCanceladaPorHotel(reserva, motivo);
        Reserva guardada = reservaRepository.save(reserva);
        notifier.reservaCanceladaPorHotel(guardada);
        return guardada;
    }

    private void marcarCanceladaPorHotel(Reserva reserva, String motivo) {
        reserva.setEstado(EstadoReserva.CANCELADA);
        reserva.setMotivoCancelacion(motivo.trim());
        reserva.setCanceladaPorHotel(true);
    }

    /** Libera las fechas de las reservas que no se pagaron dentro del plazo. Devuelve cuántas caducó. */
    @Transactional
    public int caducarPendientesSinPago(LocalDateTime limite) {
        List<Reserva> vencidas = reservaRepository.findByEstadoAndCreadaEnBefore(EstadoReserva.PENDIENTE, limite);
        for (Reserva r : vencidas) {
            r.setEstado(EstadoReserva.CANCELADA);
            r.setMotivoCancelacion("El pago no se completó a tiempo");
            r.setCanceladaPorHotel(false);
        }
        reservaRepository.saveAll(vencidas);
        return vencidas.size();
    }

    // ==================== CREAR RESERVA ====================

    @Transactional
    public Reserva reservarHabitaciones(Long hotelId, ReservaRequest dto, User user) {
        if (user == null) {
            throw new ValidationException("usuario", "Debe estar autenticado para realizar una reserva");
        }

        Hotel hotel = hotelService.buscarPorId(hotelId);
        validarFechas(dto.fechaInicio(), dto.fechaFin(), true);

        List<Habitacion> habitaciones = validarYObtenerHabitaciones(
                hotel, dto.habitacionesIds(), dto.fechaInicio(), dto.fechaFin());

        long noches = calcularNoches(dto.fechaInicio(), dto.fechaFin());
        BigDecimal total = calcularTotal(habitaciones, noches);

        Reserva reserva = new Reserva();
        reserva.setFechaInicio(dto.fechaInicio());
        reserva.setFechaFin(dto.fechaFin());
        reserva.setUser(user);
        reserva.setHotel(hotel);
        reserva.setTotal(total);
        reserva.setEstado(EstadoReserva.PENDIENTE);

        for (Habitacion hab : habitaciones) {
            DetalleReserva det = new DetalleReserva();
            det.setHabitacion(hab);
            det.setPrecioNoche(hab.getPrecio());
            reserva.addDetalle(det);
        }

        return reservaRepository.save(reserva);
    }

    // ==================== ACTUALIZAR RESERVA (ADMIN) ====================

    @Transactional
    public Reserva actualizarReservaAdmin(Long id, ReservaAdminUpdateDTO dto) {
        Reserva reserva = buscarPorId(id);
        // El admin puede corregir reservas que ya empezaron: no exige anticipación.
        validarFechas(dto.fechaInicio(), dto.fechaFin(), false);

        if (dto.hotelId() != null && !dto.hotelId().equals(reserva.getHotel().getId())) {
            reserva.setHotel(hotelService.buscarPorId(dto.hotelId()));
        }

        boolean nuevaCancelacion = dto.estado() == EstadoReserva.CANCELADA
                && reserva.getEstado() != EstadoReserva.CANCELADA;
        if (nuevaCancelacion && (dto.motivo() == null || dto.motivo().isBlank())) {
            throw new ValidationException("motivo", "Indica el motivo de la cancelación");
        }

        reserva.setFechaInicio(dto.fechaInicio());
        reserva.setFechaFin(dto.fechaFin());
        reserva.setEstado(dto.estado());
        if (nuevaCancelacion) {
            marcarCanceladaPorHotel(reserva, dto.motivo());
        } else if (dto.estado() != EstadoReserva.CANCELADA) {
            reserva.setMotivoCancelacion(null);
            reserva.setCanceladaPorHotel(null);
        }

        actualizarHabitacionesReserva(reserva, dto);

        Reserva guardada = reservaRepository.save(reserva);
        if (nuevaCancelacion) {
            notifier.reservaCanceladaPorHotel(guardada);
        }
        return guardada;
    }

    // ==================== ACTUALIZAR FECHAS (PÚBLICO) ====================

    @Transactional
    public Reserva actualizarFechas(Long id, LocalDate fechaInicio, LocalDate fechaFin) {
        Reserva reserva = buscarPorId(id);

        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new BusinessException(
                    "Solo se pueden cambiar las fechas de una reserva pendiente de pago. Estado actual: " + reserva.getEstado(),
                    "ESTADO_INVALIDO"
            );
        }

        validarFechas(fechaInicio, fechaFin, true);

        List<Long> habitacionIds = reserva.getDetalles().stream()
                .map(d -> d.getHabitacion().getId())
                .toList();
        habitacionService.buscarPorIds(habitacionIds); // lock

        for (Long habitacionId : habitacionIds) {
            if (!habitacionService.estaDisponible(habitacionId, fechaInicio, fechaFin, reserva.getId())) {
                throw new ConflictException(
                        "Una de las habitaciones no está disponible para las nuevas fechas",
                        "HABITACION_NO_DISPONIBLE"
                );
            }
        }

        long noches = calcularNoches(fechaInicio, fechaFin);
        BigDecimal nuevoTotal = reserva.getDetalles().stream()
                .map(d -> d.getPrecioNoche().multiply(BigDecimal.valueOf(noches)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        reserva.setFechaInicio(fechaInicio);
        reserva.setFechaFin(fechaFin);
        reserva.setTotal(nuevoTotal);

        return reservaRepository.save(reserva);
    }

    // ==================== CONFIRMAR PAGO ====================

    @Transactional
    public Reserva confirmarPago(Long id) {
        Reserva reserva = buscarPorId(id);

        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new BusinessException(
                    "Solo se pueden confirmar reservas pendientes. Estado actual: " + reserva.getEstado(),
                    "ESTADO_INVALIDO"
            );
        }

        reserva.setEstado(EstadoReserva.CONFIRMADA);
        return reservaRepository.save(reserva);
    }

    /** Confirma la reserva registrando el pago de Mercado Pago que la respalda. */
    @Transactional
    public Reserva confirmarPago(Long id, Long mpPaymentId) {
        Reserva reserva = buscarPorId(id);
        reserva.setMpPaymentId(mpPaymentId);
        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new BusinessException(
                    "Solo se pueden confirmar reservas pendientes. Estado actual: " + reserva.getEstado(),
                    "ESTADO_INVALIDO"
            );
        }
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        return reservaRepository.save(reserva);
    }

    // ==================== MÉTODOS PRIVADOS ====================

    private static final ZoneId ZONA_NEGOCIO = ZoneId.of("America/Lima");

    private void validarFechas(LocalDate fechaInicio, LocalDate fechaFin, boolean exigirAnticipacion) {
        LocalDate maniana = LocalDate.now(ZONA_NEGOCIO).plusDays(1);

        if (exigirAnticipacion && fechaInicio.isBefore(maniana)) {
            throw new BusinessException(
                    "Las reservas deben realizarse con al menos 24 horas de anticipación. La fecha mínima de check-in es: " + maniana,
                    "FECHA_MINIMA_24_HORAS"
            );
        }

        if (fechaFin.isBefore(fechaInicio) || fechaFin.isEqual(fechaInicio)) {
            throw new BusinessException(
                    "La fecha de salida debe ser posterior a la fecha de entrada",
                    "FECHA_FIN_INVALIDA"
            );
        }
    }

    private List<Habitacion> validarYObtenerHabitaciones(
            Hotel hotel, List<Long> habitacionesIds, LocalDate inicio, LocalDate fin) {

        List<Habitacion> habitaciones = habitacionService.buscarPorIds(habitacionesIds);

        if (habitaciones.size() != habitacionesIds.size()) {
            List<Long> encontrados = habitaciones.stream().map(Habitacion::getId).toList();
            List<Long> noEncontrados = habitacionesIds.stream()
                    .filter(id -> !encontrados.contains(id))
                    .toList();
            throw new EntityNotFoundException("Una o más habitaciones no fueron encontradas: " + noEncontrados);
        }

        for (Habitacion h : habitaciones) {
            if (!h.getHotel().getId().equals(hotel.getId())) {
                throw new BusinessException(
                        String.format("La habitación %d no pertenece al hotel '%s'", h.getId(), hotel.getNombre()),
                        "HABITACION_HOTEL_INCORRECTO"
                );
            }
        }

        for (Habitacion h : habitaciones) {
            if (!habitacionService.estaDisponible(h.getId(), inicio, fin)) {
                throw new ConflictException(
                        String.format("La habitación %s no está disponible para las fechas seleccionadas", h.getNumero()),
                        "HABITACION_NO_DISPONIBLE"
                );
            }
        }

        return habitaciones;
    }

    private BigDecimal calcularTotal(List<Habitacion> habitaciones, long noches) {
        return habitaciones.stream()
                .map(h -> h.getPrecio().multiply(BigDecimal.valueOf(noches)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long calcularNoches(LocalDate inicio, LocalDate fin) {
        long noches = ChronoUnit.DAYS.between(inicio, fin);
        return noches > 0 ? noches : 1;
    }

    private void actualizarHabitacionesReserva(Reserva reserva, ReservaAdminUpdateDTO dto) {
        List<Long> ids = dto.habitaciones().stream().distinct().toList();
        List<Habitacion> habitaciones = habitacionService.buscarPorIds(ids);

        if (habitaciones.size() != ids.size()) {
            throw new EntityNotFoundException("Una o más habitaciones no fueron encontradas");
        }

        Long hotelId = reserva.getHotel().getId();
        boolean ocupa = dto.estado() != EstadoReserva.CANCELADA;

        for (Habitacion h : habitaciones) {
            if (!h.getHotel().getId().equals(hotelId)) {
                throw new BusinessException(
                        String.format("La habitación %s no pertenece al hotel de la reserva", h.getNumero()),
                        "HABITACION_HOTEL_INCORRECTO"
                );
            }
            if (ocupa && !habitacionService.estaDisponible(h.getId(), dto.fechaInicio(), dto.fechaFin(), reserva.getId())) {
                throw new ConflictException(
                        String.format("La habitación %s no está disponible para las fechas seleccionadas", h.getNumero()),
                        "HABITACION_NO_DISPONIBLE"
                );
            }
        }

        reserva.getDetalles().clear();

        long noches = calcularNoches(dto.fechaInicio(), dto.fechaFin());
        BigDecimal total = BigDecimal.ZERO;

        for (Habitacion h : habitaciones) {
            DetalleReserva det = new DetalleReserva();
            det.setReserva(reserva);
            det.setHabitacion(h);
            det.setPrecioNoche(h.getPrecio());
            reserva.getDetalles().add(det);

            total = total.add(h.getPrecio().multiply(BigDecimal.valueOf(noches)));
        }

        reserva.setTotal(total);
    }
}
