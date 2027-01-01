package com.ordearly.ordearly.empresa.domain;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitacionRepository extends JpaRepository<Invitacion, Long> {
    List<Invitacion> findTop100ByOrderByIdDesc();

    Optional<Invitacion> findByTokenHash(String tokenHash);

    /** Bloquea la invitación para que dos registros simultáneos no usen el mismo enlace. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invitacion from Invitacion invitacion where invitacion.tokenHash = :tokenHash")
    Optional<Invitacion> findForUpdateByTokenHash(@Param("tokenHash") String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invitacion from Invitacion invitacion where invitacion.id = :id")
    Optional<Invitacion> findForUpdateById(@Param("id") Long id);
}
