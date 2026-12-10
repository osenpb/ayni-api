package com.osen.sistema_reservas.auth.infraestructure.notifications;

import com.osen.sistema_reservas.auth.domain.port.out.ResetPasswordNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Envía el correo por SMTP si hay servidor configurado (spring.mail.host). Sin SMTP, que es el caso de
 * desarrollo, deja el enlace en el log del servidor para poder probar el flujo.
 */
@Component
public class MailResetPasswordNotifier implements ResetPasswordNotifier {

    private static final Logger log = LoggerFactory.getLogger(MailResetPasswordNotifier.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remitente;

    public MailResetPasswordNotifier(ObjectProvider<JavaMailSender> mailSender,
                                     @Value("${app.mail.from:no-reply@ayni.local}") String remitente) {
        this.mailSender = mailSender;
        this.remitente = remitente;
    }

    @Override
    public void enviarEnlace(String emailDestino, String nombre, String enlace, int minutosValidez) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("SMTP no configurado (spring.mail.host). Enlace de recuperación para {}: {}", emailDestino, enlace);
            return;
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(emailDestino);
        mensaje.setSubject("Restablece tu contraseña · Ayni");
        mensaje.setText("Hola " + nombre + ",\n\n"
                + "Recibimos una solicitud para restablecer tu contraseña. Usa este enlace "
                + "(válido por " + minutosValidez + " minutos):\n\n" + enlace + "\n\n"
                + "Si no fuiste tú, ignora este mensaje: tu contraseña no cambiará.\n\nEquipo Ayni");
        try {
            sender.send(mensaje);
        } catch (Exception e) {
            // No se propaga: la respuesta pública debe ser idéntica exista o no la cuenta.
            log.error("No se pudo enviar el correo de recuperación a {}: {}", emailDestino, e.getMessage());
        }
    }
}
