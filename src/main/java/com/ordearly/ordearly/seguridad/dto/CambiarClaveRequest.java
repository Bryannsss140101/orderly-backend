package com.ordearly.ordearly.seguridad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarClaveRequest(@NotBlank @Size(max = 100) String actual,
        @NotBlank @Size(min = 6, max = 72) String nueva) {
}
