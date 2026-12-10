package com.osen.sistema_reservas.core.reserva.infrastructure.notifications;

import com.osen.sistema_reservas.core.reserva.domain.model.Reserva;
import com.osen.sistema_reservas.core.reserva.domain.port.out.ReservaNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Correo por SMTP si está configurado; en desarrollo deja el aviso en el log. */
@Component
public class MailReservaNotifier implements ReservaNotifier {

    private static final Logger log = LoggerFactory.getLogger(MailReservaNotifier.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remitente;

    public MailReservaNotifier(ObjectProvider<JavaMailSender> mailSender,
                               @Value("${app.mail.from:no-reply@ayni.local}") String remitente) {
        this.mailSender = mailSender;
        this.remitente = remitente;
    }

    @Override
    public void reservaCanceladaPorHotel(Reserva reserva) {
        var usuario = reserva.getUser();
        if (usuario == null || usuario.getEmail() == null) {
            return;
        }
        String texto = "Hola " + usuario.getNombre() + ",\n\n"
                + "Lamentamos informarte que tu reserva N.º " + reserva.getId() + " en "
                + reserva.getHotel().getNombre() + " (" + reserva.getFechaInicio() + " al "
                + reserva.getFechaFin() + ") fue cancelada por el hotel.\n\n"
                + "Motivo: " + reserva.getMotivoCancelacion() + "\n\n"
                + "Si ya realizaste el pago, nos pondremos en contacto contigo para gestionar la devolución. "
                + "Puedes consultar el detalle en Mi cuenta.\n\nEquipo Ayni";
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("SMTP no configurado. Aviso de cancelación para {}:\n{}", usuario.getEmail(), texto);
            return;
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(usuario.getEmail());
        mensaje.setSubject("Tu reserva N.º " + reserva.getId() + " fue cancelada · Ayni");
        mensaje.setText(texto);
        try {
            sender.send(mensaje);
        } catch (Exception e) {
            log.error("No se pudo avisar de la cancelación a {}: {}", usuario.getEmail(), e.getMessage());
        }
    }
}
