package com.ordearly.ordearly.empresa.dto;

import com.ordearly.ordearly.empresa.domain.EstadoInvitacion;
import com.ordearly.ordearly.empresa.domain.Invitacion;
import java.time.LocalDateTime;

/** {@code token} solo llega al crearla; después no se puede volver a ver. */
public record InvitacionResponse(Long id, String negocio, EstadoInvitacion estado, LocalDateTime creadaEn,
        LocalDateTime venceEn, String empresa, String token) {
    public static InvitacionResponse from(Invitacion invitacion, LocalDateTime ahora, String token) {
        return new InvitacionResponse(invitacion.getId(), invitacion.getNegocio(), invitacion.estado(ahora),
                invitacion.getCreadaEn(), invitacion.getVenceEn(),
                invitacion.getEmpresa() == null ? null : invitacion.getEmpresa().getNombre(), token);
    }
}
