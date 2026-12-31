package com.ordearly.ordearly.seguridad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecuperarClaveRequest(@NotBlank @Size(max = 100) String username,
        @NotBlank @Size(max = 200) String codigo, @NotBlank @Size(min = 10, max = 72) String nueva) {
}
