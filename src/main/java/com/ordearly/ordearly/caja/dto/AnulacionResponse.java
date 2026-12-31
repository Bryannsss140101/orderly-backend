package com.ordearly.ordearly.caja.dto;

import com.ordearly.ordearly.caja.domain.MetodoPagoCaja;
import com.ordearly.ordearly.caja.domain.Pago;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AnulacionResponse(Long id, Long pedidoId, MetodoPagoCaja metodoPago, BigDecimal monto,
        LocalDateTime anuladoEn, String anuladoPor, String motivo) {
    public static AnulacionResponse from(Pago pago) {
        return new AnulacionResponse(pago.getId(), pago.getPedido().getId(), pago.getMetodoPago(), pago.getMonto(),
                pago.getAnuladoEn(), pago.getAnuladoPor(), pago.getMotivoAnulacion());
    }
}
