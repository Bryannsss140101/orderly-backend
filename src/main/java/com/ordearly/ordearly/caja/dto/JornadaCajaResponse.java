package com.ordearly.ordearly.caja.dto;

import com.ordearly.ordearly.caja.domain.JornadaCaja;
import com.ordearly.ordearly.caja.domain.EstadoJornada;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record JornadaCajaResponse(Long id, LocalDate fecha, BigDecimal montoApertura,
        LocalDateTime fechaHoraApertura, LocalDateTime fechaHoraCierre, EstadoJornada estado,
        BigDecimal totalPagos, BigDecimal totalGastos, BigDecimal saldoNeto,
        BigDecimal montoContado, BigDecimal descuadre,
        BigDecimal pagosEfectivo, BigDecimal gastosEfectivo) {
    public static JornadaCajaResponse from(JornadaCaja jornada, TotalesTurno pagos, TotalesTurno gastos) {
        BigDecimal saldoNeto = jornada.getMontoApertura().add(pagos.total()).subtract(gastos.total());
        return new JornadaCajaResponse(jornada.getId(), jornada.getFecha(), jornada.getMontoApertura(),
                jornada.getFechaHoraApertura(), jornada.getFechaHoraCierre(), jornada.getEstado(),
                pagos.total(), gastos.total(), saldoNeto, jornada.getMontoContado(), jornada.getDescuadre(),
                pagos.efectivo(), gastos.efectivo());
    }
}
