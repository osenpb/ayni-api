package com.osen.sistema_reservas.auth.domain.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Token de un solo uso para restablecer la clave. Solo se guarda su hash (SHA-256), nunca el token. */
@Entity
@Table(name = "password_reset_token", indexes = {
        @Index(name = "idx_prt_hash", columnList = "token_hash", unique = true),
        @Index(name = "idx_prt_user", columnList = "user_id")
})
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private LocalDateTime creadoEn;

    @Column(nullable = false)
    private LocalDateTime expiraEn;

    private LocalDateTime usadoEn;

    public PasswordResetToken() { }

    public PasswordResetToken(User user, String tokenHash, LocalDateTime creadoEn, LocalDateTime expiraEn) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.creadoEn = creadoEn;
        this.expiraEn = expiraEn;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getTokenHash() { return tokenHash; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public LocalDateTime getExpiraEn() { return expiraEn; }
    public LocalDateTime getUsadoEn() { return usadoEn; }
    public void setUsadoEn(LocalDateTime usadoEn) { this.usadoEn = usadoEn; }

    public boolean estaVigente(LocalDateTime ahora) {
        return usadoEn == null && expiraEn.isAfter(ahora);
    }
}
