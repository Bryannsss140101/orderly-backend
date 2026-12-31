package com.ordearly.ordearly.seguridad.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Código secreto definido en una variable del servidor. Si está vacío, la función queda cerrada. */
final class CodigoServidor {
    private final String valor;
    private final String mensajeCerrado;

    CodigoServidor(String variable, String valor, String mensajeCerrado) {
        this.valor = valor.trim();
        this.mensajeCerrado = mensajeCerrado;
        if (!this.valor.isEmpty() && this.valor.length() < 12) {
            throw new IllegalStateException(variable + " debe tener al menos 12 caracteres");
        }
    }

    void exigir(String codigo) {
        if (valor.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, mensajeCerrado);
        }
        if (codigo == null || !MessageDigest.isEqual(valor.getBytes(StandardCharsets.UTF_8),
                codigo.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El código no es correcto");
        }
    }
}
