package com.ordearly.ordearly;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import jakarta.persistence.EntityManager;
import tools.jackson.databind.JsonNode;

class InvitacionTests extends ApiTests {
	private static final String RUTA = "/api/v1/invitaciones";
	@Autowired private JdbcTemplate jdbc;
	@Autowired private EntityManager entidades;

	@BeforeEach
	void sinPlataforma() {
		jdbc.update("UPDATE empresas SET plataforma = FALSE");
	}

	@Test
	void laPrimeraEmpresaAdministraYLaInvitadaNo() throws Exception {
		entrar();
		assertThat(yo().get("plataforma").asBoolean()).isTrue();
		JsonNode invitacion = invitar();
		String enlace = invitacion.get("token").asString();
		String duenio = token;

		token = null;
		assertThat(leer(consultar(enlace)).get("negocio").asString()).isEqualTo("Pollería Sol");
		MockHttpServletResponse registro = usar(enlace, UUID.randomUUID().toString());
		assertThat(registro.getStatus()).isEqualTo(201);
		token = leer(registro).get("token").asString();
		local = leer(registro).get("localId").asLong();
		assertThat(yo().get("plataforma").asBoolean()).isFalse();
		assertThat(llamar(HttpMethod.GET, RUTA, null).getStatus()).isEqualTo(403);
		assertThat(llamar(HttpMethod.POST, RUTA, "{\"negocio\":\"Otro\"}").getStatus()).isEqualTo(403);
		assertThat(llamar(HttpMethod.DELETE, RUTA + "/" + invitacion.get("id").asLong(), null).getStatus()).isEqualTo(403);

		token = duenio;
		JsonNode lista = leer(llamar(HttpMethod.GET, RUTA, null));
		assertThat(lista.get(0).get("estado").asString()).isEqualTo("USADA");
		assertThat(lista.get(0).get("empresa").asString()).isEqualTo("Sol SAC");
		assertThat(lista.get(0).get("token").isNull()).isTrue();
		assertThat(llamar(HttpMethod.DELETE, RUTA + "/" + lista.get(0).get("id").asLong(), null).getStatus()).isEqualTo(409);
	}

	@Test
	void elEnlaceSirveUnaSolaVezYSobreviveAUnUsuarioRepetido() throws Exception {
		entrar();
		String enlace = invitar().get("token").asString();
		token = null;
		assertThat(usar(enlace, admin).getStatus()).isEqualTo(409);
		assertThat(consultar(enlace).getStatus()).isEqualTo(200);
		assertThat(usar(enlace, UUID.randomUUID().toString()).getStatus()).isEqualTo(201);
		assertThat(usar(enlace, UUID.randomUUID().toString()).getStatus()).isEqualTo(410);
		assertThat(consultar(enlace).getStatus()).isEqualTo(410);
	}

	@Test
	void rechazaEnlacesInventadosAnuladosYVencidos() throws Exception {
		entrar();
		JsonNode anulada = invitar();
		assertThat(llamar(HttpMethod.DELETE, RUTA + "/" + anulada.get("id").asLong(), null).getStatus()).isEqualTo(204);
		JsonNode vencida = invitar();
		entidades.flush();
		jdbc.update("UPDATE invitaciones SET vence_en = creada_en - INTERVAL '1 second' WHERE id = ?", vencida.get("id").asLong());
		entidades.clear();
		token = null;
		for (String enlace : new String[] {anulada.get("token").asString(), vencida.get("token").asString()}) {
			assertThat(consultar(enlace).getStatus()).isEqualTo(410);
			assertThat(usar(enlace, UUID.randomUUID().toString()).getStatus()).isEqualTo(410);
		}
		assertThat(usar("inventado", UUID.randomUUID().toString()).getStatus()).isEqualTo(404);
		assertThat(llamar(HttpMethod.GET, RUTA, null).getStatus()).isEqualTo(401);
	}

	@Test
	void unMozoNoInvitaYElTokenNoSeGuarda() throws Exception {
		entrar();
		String enlace = invitar().get("token").asString();
		entidades.flush();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM invitaciones WHERE token_hash = ?", Integer.class, enlace)).isZero();
		String mozo = UUID.randomUUID().toString();
		assertThat(llamar(HttpMethod.POST, "/api/v1/auth/register", """
				{"nombre":"Mozo","username":"%s","password":"clave-de-prueba","rol":"MOZO","localId":%d}
				""".formatted(mozo, local)).getStatus()).isEqualTo(201);
		token = leer(llamar(HttpMethod.POST, "/api/v1/auth/login",
				"{\"username\":\"" + mozo + "\",\"password\":\"clave-de-prueba\"}")).get("token").asString();
		assertThat(llamar(HttpMethod.POST, RUTA, "{\"negocio\":\"Otro\"}").getStatus()).isEqualTo(403);
		assertThat(yo().get("plataforma").asBoolean()).isFalse();
	}

	@Test
	void laSegundaEmpresaCreadaConElCodigoNoAdministra() throws Exception {
		entrar();
		token = leer(registrar("codigo-de-prueba")).get("token").asString();
		assertThat(yo().get("plataforma").asBoolean()).isFalse();
	}

	private JsonNode yo() throws Exception {
		return leer(llamar(HttpMethod.GET, "/api/v1/auth/me", null));
	}

	private JsonNode invitar() throws Exception {
		return leer(llamar(HttpMethod.POST, RUTA, "{\"negocio\":\"Pollería Sol\"}"));
	}

	private MockHttpServletResponse consultar(String enlace) throws Exception {
		return llamar(HttpMethod.POST, "/api/v1/auth/invitacion", "{\"token\":\"" + enlace + "\"}");
	}

	private MockHttpServletResponse usar(String enlace, String username) throws Exception {
		return llamar(HttpMethod.POST, "/api/v1/auth/registro-empresa", """
				{"empresa":"Sol SAC","local":"Centro","nombre":"Luz","username":"%s","password":"clave-de-prueba","invitacion":"%s"}
				""".formatted(username, enlace));
	}
}
