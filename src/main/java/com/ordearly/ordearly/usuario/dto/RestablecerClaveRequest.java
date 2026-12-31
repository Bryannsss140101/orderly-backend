package com.ordearly.ordearly.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestablecerClaveRequest(@NotBlank @Size(min = 6, max = 72) String nueva) {
}
