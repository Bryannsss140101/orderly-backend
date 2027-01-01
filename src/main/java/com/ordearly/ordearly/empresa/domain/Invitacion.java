package com.ordearly.ordearly.empresa.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Permite crear una sola empresa. El token solo existe en el enlace; aquí queda su huella. */
@Entity
@Table(name = "invitaciones")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invitacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String negocio;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false, length = 100)
    private String creadaPor;

    @Column(nullable = false)
    private LocalDateTime creadaEn;

    @Column(nullable = false)
    private LocalDateTime venceEn;

    private LocalDateTime anuladaEn;

    private LocalDateTime usadaEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    public Invitacion(String negocio, String tokenHash, String creadaPor, LocalDateTime creadaEn,
            LocalDateTime venceEn) {
        this.negocio = negocio.trim();
        this.tokenHash = tokenHash;
        this.creadaPor = creadaPor;
        this.creadaEn = creadaEn;
        this.venceEn = venceEn;
    }

    public EstadoInvitacion estado(LocalDateTime ahora) {
        if (usadaEn != null) return EstadoInvitacion.USADA;
        if (anuladaEn != null) return EstadoInvitacion.ANULADA;
        return ahora.isBefore(venceEn) ? EstadoInvitacion.PENDIENTE : EstadoInvitacion.VENCIDA;
    }

    public void anular(LocalDateTime ahora) {
        this.anuladaEn = ahora;
    }

    public void usar(Empresa empresa, LocalDateTime ahora) {
        this.empresa = empresa;
        this.usadaEn = ahora;
    }
}
