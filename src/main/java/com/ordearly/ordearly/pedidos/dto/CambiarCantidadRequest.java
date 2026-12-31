package com.ordearly.ordearly.pedidos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CambiarCantidadRequest(@NotNull @PositiveOrZero Integer cantidad) {
}
