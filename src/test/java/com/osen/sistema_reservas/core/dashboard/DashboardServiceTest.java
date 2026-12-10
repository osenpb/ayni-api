package com.osen.sistema_reservas.core.dashboard;

import com.osen.sistema_reservas.core.dashboard.application.dtos.DashboardStatsResponse;
import com.osen.sistema_reservas.core.dashboard.application.service.DashboardService;
import com.osen.sistema_reservas.core.departamento.domain.port.out.DepartamentoRepository;
import com.osen.sistema_reservas.core.habitacion.domain.port.out.HabitacionRepository;
import com.osen.sistema_reservas.core.hotel.domain.port.out.HotelRepository;
import com.osen.sistema_reservas.core.reserva.domain.model.EstadoReserva;
import com.osen.sistema_reservas.core.reserva.domain.port.out.ReservaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DashboardService - estadísticas con consultas agregadas")
class DashboardServiceTest {

    @Mock private ReservaRepository reservaRepository;
    @Mock private HotelRepository hotelRepository;
    @Mock private HabitacionRepository habitacionRepository;
    @Mock private DepartamentoRepository departamentoRepository;

    @InjectMocks private DashboardService dashboardService;

    @Test
    @DisplayName("Mapea los conteos por estado aunque la consulta devuelva el enum")
    void shouldMapEstadoEnumRows() {
        when(departamentoRepository.count()).thenReturn(3L);
        when(hotelRepository.count()).thenReturn(5L);
        when(habitacionRepository.count()).thenReturn(20L);
        when(reservaRepository.count()).thenReturn(7L);
        when(reservaRepository.countGroupByEstado()).thenReturn(List.of(
                new Object[]{EstadoReserva.CONFIRMADA, 4L},
                new Object[]{EstadoReserva.PENDIENTE, 2L}));
        when(reservaRepository.sumIngresosTotales()).thenReturn(new BigDecimal("900.00"));
        when(hotelRepository.countGroupByDepartamento()).thenReturn(List.<Object[]>of(new Object[]{"Lima", 2L}));
        when(reservaRepository.countGroupByMes(any(LocalDate.class))).thenReturn(List.of());
        when(reservaRepository.sumIngresosGroupByMes(any(LocalDate.class))).thenReturn(List.<Object[]>of(
                new Object[]{LocalDate.now().getYear(), LocalDate.now().getMonthValue(), 120.5d}));
        when(reservaRepository.findTop5HotelesByReservas()).thenReturn(List.<Object[]>of(new Object[]{"Hotel A", 3L}));
        when(reservaRepository.findTop5RecentWithRelations()).thenReturn(List.of());

        DashboardStatsResponse stats = dashboardService.obtenerEstadisticas();

        assertEquals(3, stats.totalDepartamentos());
        assertEquals(0, new BigDecimal("900.00").compareTo(stats.ingresosTotales()));
        var porEstado = stats.reservasPorEstado();
        assertEquals(3, porEstado.size());
        assertEquals(4L, porEstado.stream().filter(e -> e.estado().equals("CONFIRMADA")).findFirst().orElseThrow().cantidad());
        assertEquals(0L, porEstado.stream().filter(e -> e.estado().equals("CANCELADA")).findFirst().orElseThrow().cantidad());
        assertEquals(6, stats.ingresosPorMes().size());
    }

    @Test
    @DisplayName("Sin datos devuelve ceros y no falla")
    void shouldHandleEmptyData() {
        when(reservaRepository.sumIngresosTotales()).thenReturn(null);
        when(reservaRepository.countGroupByEstado()).thenReturn(List.of());
        when(hotelRepository.countGroupByDepartamento()).thenReturn(List.of());
        when(reservaRepository.countGroupByMes(any(LocalDate.class))).thenReturn(List.of());
        when(reservaRepository.sumIngresosGroupByMes(any(LocalDate.class))).thenReturn(List.of());
        when(reservaRepository.findTop5HotelesByReservas()).thenReturn(List.of());
        when(reservaRepository.findTop5RecentWithRelations()).thenReturn(List.of());

        DashboardStatsResponse stats = dashboardService.obtenerEstadisticas();

        assertEquals(BigDecimal.ZERO, stats.ingresosTotales());
        assertTrue(stats.topHoteles().isEmpty());
    }
}
