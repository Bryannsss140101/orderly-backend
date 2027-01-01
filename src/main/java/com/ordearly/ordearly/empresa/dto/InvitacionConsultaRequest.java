package com.ordearly.ordearly.empresa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El token viaja en el cuerpo y no en la dirección, para que no quede en registros del servidor. */
public record InvitacionConsultaRequest(@NotBlank @Size(max = 100) String token) {
}
