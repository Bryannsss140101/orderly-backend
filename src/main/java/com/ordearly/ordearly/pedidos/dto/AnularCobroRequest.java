package com.ordearly.ordearly.pedidos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnularCobroRequest(@NotBlank @Size(max = 200) String motivo) {
}
