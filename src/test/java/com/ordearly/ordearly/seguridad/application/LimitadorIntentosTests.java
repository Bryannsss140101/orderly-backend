package com.ordearly.ordearly.seguridad.application;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ordearly.ordearly.seguridad.application.LimitadorIntentos.Limite;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class LimitadorIntentosTests {
    private final Reloj reloj = new Reloj();
    private final LimitadorIntentos limitador = new LimitadorIntentos(reloj);
    private final List<Limite> limites = List.of(new Limite("ana-ip", 3), new Limite("ip", 5));

    @Test
    void bloqueaAlSuperarElLimiteYLiberaAlVencer() {
        for (int i = 0; i < 3; i++) limitador.registrar(limites);
        var error = assertThrows(ResponseStatusException.class, () -> limitador.registrar(limites));
        assertEquals(429, error.getStatusCode().value());
        assertEquals("Demasiados intentos. Espera 10 minutos y vuelve a probar.", error.getReason());
        reloj.avanzar(LimitadorIntentos.VENTANA);
        assertDoesNotThrow(() -> limitador.registrar(limites));
    }

    @Test
    void elAciertoReiniciaLaCuentaSinPerdonarFallosDeOtros() {
        limitador.registrar(limites);
        limitador.registrar(limites);
        limitador.registrar(limites);
        limitador.acierto(limites);
        limitador.registrar(limites); // ip: 3
        limitador.registrar(limites); // ip: 4
        limitador.registrar(limites); // ip: 5
        assertThrows(ResponseStatusException.class, () -> limitador.registrar(List.of(new Limite("ip", 5))));
    }

    private static final class Reloj extends Clock {
        private Instant ahora = Instant.parse("2027-01-01T00:00:00Z");
        void avanzar(Duration duracion) { ahora = ahora.plus(duracion); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }
}
