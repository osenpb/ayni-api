package com.osen.sistema_reservas.auth.domain.port.out;

import com.osen.sistema_reservas.auth.domain.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @Query("SELECT t FROM PasswordResetToken t JOIN FETCH t.user WHERE t.tokenHash = :hash")
    Optional<PasswordResetToken> findByTokenHashWithUser(@Param("hash") String hash);

    boolean existsByUserIdAndCreadoEnAfter(Long userId, LocalDateTime desde);

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.usadoEn = :ahora WHERE t.user.id = :userId AND t.usadoEn IS NULL")
    int invalidarPendientes(@Param("userId") Long userId, @Param("ahora") LocalDateTime ahora);
}
