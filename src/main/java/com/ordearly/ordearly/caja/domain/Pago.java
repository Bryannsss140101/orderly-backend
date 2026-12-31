package com.ordearly.ordearly.caja.domain;

import com.ordearly.ordearly.pedidos.domain.Pedido;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pagos", indexes = {
        @Index(name = "idx_pagos_jornada_fecha", columnList = "jornada_caja_id, fecha_hora"),
        @Index(name = "idx_pagos_metodo_fecha", columnList = "metodo_pago, fecha_hora"),
        @Index(name = "idx_pagos_pedido", columnList = "pedido_id")
})
public class Pago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jornada_caja_id", nullable = false)
    private JornadaCaja jornadaCaja;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false)
    private MetodoPagoCaja metodoPago;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "anulado_en")
    private LocalDateTime anuladoEn;

    @Column(name = "anulado_por", length = 100)
    private String anuladoPor;

    @Column(name = "motivo_anulacion", length = 200)
    private String motivoAnulacion;

    protected Pago() {
    }

    public Pago(Pedido pedido, JornadaCaja jornadaCaja, MetodoPagoCaja metodoPago,
            BigDecimal monto, LocalDateTime fechaHora) {
        this.pedido = pedido;
        this.jornadaCaja = jornadaCaja;
        this.metodoPago = metodoPago;
        this.monto = monto;
        this.fechaHora = fechaHora;
    }

    public void anular(String usuario, String motivo) {
        this.anuladoEn = LocalDateTime.now();
        this.anuladoPor = usuario;
        this.motivoAnulacion = motivo;
    }

    public LocalDateTime getAnuladoEn() { return anuladoEn; }
    public String getAnuladoPor() { return anuladoPor; }
    public String getMotivoAnulacion() { return motivoAnulacion; }
    public Long getId() { return id; }
    public Pedido getPedido() { return pedido; }
    public JornadaCaja getJornadaCaja() { return jornadaCaja; }
    public MetodoPagoCaja getMetodoPago() { return metodoPago; }
    public BigDecimal getMonto() { return monto; }
    public LocalDateTime getFechaHora() { return fechaHora; }
}
