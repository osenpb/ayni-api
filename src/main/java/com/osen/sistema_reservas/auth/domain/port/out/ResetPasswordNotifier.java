package com.osen.sistema_reservas.auth.domain.port.out;

/** Canal por el que se entrega al usuario el enlace para restablecer su clave. */
public interface ResetPasswordNotifier {
    void enviarEnlace(String emailDestino, String nombre, String enlace, int minutosValidez);
}
