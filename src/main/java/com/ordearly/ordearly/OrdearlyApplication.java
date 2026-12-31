package com.ordearly.ordearly;

import java.time.ZoneId;
import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OrdearlyApplication {

	static final String ZONA_POR_DEFECTO = "America/Lima";

	public static void main(String[] args) {
		configurarZonaHoraria(System.getenv("APP_TIMEZONE"));
		SpringApplication.run(OrdearlyApplication.class, args);
	}

	/**
	 * Las fechas se guardan en hora local. Los servidores en la nube usan UTC, que movería
	 * las ventas de la noche al día siguiente.
	 */
	static void configurarZonaHoraria(String zona) {
		// ZoneId falla si la zona no existe; TimeZone usaría GMT sin avisar.
		TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of(zona == null || zona.isBlank() ? ZONA_POR_DEFECTO : zona.trim())));
	}

}
