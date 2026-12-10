package com.osen.sistema_reservas.core.contacto.domain.port.out;

import com.osen.sistema_reservas.core.contacto.domain.model.MensajeContacto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensajeContactoRepository extends JpaRepository<MensajeContacto, Long> {
    List<MensajeContacto> findAllByOrderByFechaCreacionDesc();
}
