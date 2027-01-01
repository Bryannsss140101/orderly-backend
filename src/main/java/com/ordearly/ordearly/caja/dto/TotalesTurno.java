package com.ordearly.ordearly.caja.dto;

import java.math.BigDecimal;

/** Suma de un turno de caja y la parte que fue en efectivo. */
public record TotalesTurno(BigDecimal total, BigDecimal efectivo) {
    public static final TotalesTurno CERO = new TotalesTurno(BigDecimal.ZERO, BigDecimal.ZERO);
}
