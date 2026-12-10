package com.osen.sistema_reservas.core.reserva.domain.model;

import com.osen.sistema_reservas.auth.domain.model.User;
import com.osen.sistema_reservas.core.detalle_reserva.domain.model.DetalleReserva;
import com.osen.sistema_reservas.core.hotel.domain.model.Hotel;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@org.hibernate.annotations.Check(name = "chk_reserva_fechas", constraints = "fecha_fin > fecha_inicio")
@org.hibernate.annotations.Check(name = "chk_reserva_total", constraints = "total >= 0")
@Table(name = "reserva", indexes = {
    @Index(name = "idx_reserva_hotel", columnList = "hotel_id"),
    @Index(name = "idx_reserva_user", columnList = "user_id"),
    @Index(name = "idx_reserva_fechas", columnList = "fecha_inicio, fecha_fin"),
    @Index(name = "idx_reserva_estado", columnList = "estado"),
    @Index(name = "idx_reserva_fecha_reserva", columnList = "fecha_reserva")
})
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDate fechaReserva;

    @Column(nullable = false)
    private LocalDate fechaInicio;

    @Column(nullable = false)
    private LocalDate fechaFin;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReserva estado;

    /** ID del pago aprobado en Mercado Pago (null mientras no se haya pagado). */
    @Column(name = "mp_payment_id", unique = true)
    private Long mpPaymentId;

    /** Momento exacto de creación; permite caducar las reservas que nunca se pagaron. */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadaEn;

    /** Por qué se canceló (visible para el huésped). Null si no está cancelada. */
    @Column(length = 500)
    private String motivoCancelacion;

    /** true si la canceló el hotel/administración; false o null si fue el huésped o el sistema. */
    private Boolean canceladaPorHotel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @OneToMany(mappedBy = "reserva", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleReserva> detalles = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    public void addDetalle(DetalleReserva detalle) {
        detalle.setReserva(this);
        this.detalles.add(detalle);
    }

    public Reserva() { }

    public Reserva(Long id, LocalDate fechaReserva, LocalDate fechaInicio, LocalDate fechaFin,
                   BigDecimal total, EstadoReserva estado, User user, List<DetalleReserva> detalles, Hotel hotel) {
        this.id = id;
        this.fechaReserva = fechaReserva;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.total = total;
        this.estado = estado;
        this.user = user;
        this.detalles = detalles;
        this.hotel = hotel;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getFechaReserva() { return fechaReserva; }
    public void setFechaReserva(LocalDate fechaReserva) { this.fechaReserva = fechaReserva; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
    public Long getMpPaymentId() { return mpPaymentId; }
    public void setMpPaymentId(Long mpPaymentId) { this.mpPaymentId = mpPaymentId; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
    public String getMotivoCancelacion() { return motivoCancelacion; }
    public void setMotivoCancelacion(String motivoCancelacion) { this.motivoCancelacion = motivoCancelacion; }
    public Boolean getCanceladaPorHotel() { return canceladaPorHotel; }
    public void setCanceladaPorHotel(Boolean canceladaPorHotel) { this.canceladaPorHotel = canceladaPorHotel; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public List<DetalleReserva> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleReserva> detalles) { this.detalles = detalles; }
    public Hotel getHotel() { return hotel; }
    public void setHotel(Hotel hotel) { this.hotel = hotel; }
}
