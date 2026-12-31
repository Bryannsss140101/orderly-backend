package com.ordearly.ordearly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.DateTimeException;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ZonaHorariaTests {
	private final TimeZone original = TimeZone.getDefault();

	@AfterEach
	void restaurar() {
		TimeZone.setDefault(original);
	}

	@Test
	void usaLimaSiNoSeConfiguraOtra() {
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		OrdearlyApplication.configurarZonaHoraria(null);
		assertEquals("America/Lima", TimeZone.getDefault().getID());
		OrdearlyApplication.configurarZonaHoraria("America/Bogota");
		assertEquals("America/Bogota", TimeZone.getDefault().getID());
	}

	@Test
	void rechazaUnaZonaInexistente() {
		assertThrows(DateTimeException.class, () -> OrdearlyApplication.configurarZonaHoraria("Lima"));
	}
}
