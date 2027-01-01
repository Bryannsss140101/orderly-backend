package com.ordearly.ordearly.empresa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InvitacionRequest(@NotBlank @Size(max = 120) String negocio) {
}
