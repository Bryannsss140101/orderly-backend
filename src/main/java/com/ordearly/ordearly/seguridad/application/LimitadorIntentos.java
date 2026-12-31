package com.ordearly.ordearly.seguridad.application;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Frena la prueba masiva de contraseñas. Los contadores viven en memoria: se pierden al reiniciar
 * y no se comparten entre instancias.
 */
@Component
public class LimitadorIntentos {
    static final Duration VENTANA = Duration.ofMinutes(10);

    private final Clock clock;
    private final Map<String, Contador> contadores = new HashMap<>();
    private long proximaLimpieza;

    public LimitadorIntentos() {
        this(Clock.systemUTC());
    }

    LimitadorIntentos(Clock clock) {
        this.clock = clock;
    }

    /** Cuenta el intento antes de comprobarlo, para que las peticiones simultáneas no evadan el límite. */
    public synchronized void registrar(List<Limite> limites) {
        long ahora = clock.millis();
        limpiar(ahora);
        for (Limite limite : limites) {
            Contador contador = contadores.get(limite.clave());
            if (contador != null && contador.vence > ahora && contador.intentos >= limite.maximo()) {
                long minutos = Math.max(1, (contador.vence - ahora + 59_999) / 60_000);
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos. Espera "
                        + minutos + (minutos == 1 ? " minuto" : " minutos") + " y vuelve a probar.");
            }
        }
        for (Limite limite : limites) {
            Contador contador = contadores.get(limite.clave());
            if (contador == null || contador.vence <= ahora) {
                contador = new Contador(ahora + VENTANA.toMillis());
                contadores.put(limite.clave(), contador);
            }
            contador.intentos++;
        }
    }

    /** Un acceso correcto borra el primer límite (persona y equipo) y solo descuenta su intento de los demás. */
    public synchronized void acierto(List<Limite> limites) {
        contadores.remove(limites.get(0).clave());
        for (Limite limite : limites.subList(1, limites.size())) {
            Contador contador = contadores.get(limite.clave());
            if (contador != null && contador.intentos > 0) contador.intentos--;
        }
    }

    /** Quita el bloqueo de una persona a la que le acaban de dar una contraseña nueva. */
    public synchronized void liberarUsuario(String username) {
        String sufijo = "|" + normalizar(username);
        contadores.keySet().removeIf(clave -> clave.endsWith(sufijo));
    }

    public static String normalizar(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private void limpiar(long ahora) {
        if (ahora < proximaLimpieza) return;
        contadores.values().removeIf(contador -> contador.vence <= ahora);
        proximaLimpieza = ahora + 60_000;
    }

    public record Limite(String clave, int maximo) {
    }

    private static final class Contador {
        private final long vence;
        private int intentos;

        private Contador(long vence) {
            this.vence = vence;
        }
    }
}
