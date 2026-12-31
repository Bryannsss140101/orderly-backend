package com.ordearly.ordearly;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;

class CocinaYRegistroTests extends ApiTests {
	@Test
	void registroExigeElCodigo() throws Exception {
		assertThat(registrar(null).getStatus()).isEqualTo(403);
		assertThat(registrar("otro-codigo-malo").getStatus()).isEqualTo(403);
		assertThat(registrar("codigo-de-prueba").getStatus()).isEqualTo(201);
	}

	@Test
	void pedidoPagadoSigueEnCocinaHastaEstarListo() throws Exception {
		entrar();
		long plato = producto("COCINA", "null");
		long pedido = pedido(plato);
		assertThat(pagar(pedido)).isEqualTo("PAGADO");
		JsonNode cocina = leer(llamar(HttpMethod.GET, "/api/v1/pedidos/cocina", null));
		assertThat(cocina.size()).isEqualTo(1);
		assertThat(cocina.get(0).get("estado").asString()).isEqualTo("PAGADO");

		MockHttpServletResponse listo = estado(pedido, "LISTO");
		assertThat(listo.getStatus()).isEqualTo(200);
		assertThat(leer(listo).get("estado").asString()).isEqualTo("PAGADO");
		assertThat(leer(llamar(HttpMethod.GET, "/api/v1/pedidos/cocina", null)).size()).isZero();
		assertThat(estado(pedido, "LISTO").getStatus()).isEqualTo(409);
		assertThat(estado(pedido, "CANCELADO").getStatus()).isEqualTo(409);
	}

	@Test
	void loPagadoYaListoOSoloDeEstanteNoVuelveACocina() throws Exception {
		entrar();
		long listo = pedido(producto("COCINA", "null"));
		estado(listo, "LISTO");
		pagar(listo);
		pagar(pedido(producto("ESTANTE", "5")));
		assertThat(leer(llamar(HttpMethod.GET, "/api/v1/pedidos/cocina", null)).size()).isZero();
	}

	@Test
	void bloqueaElAccesoTrasDiezFallos() throws Exception {
		String cuerpo = "{\"username\":\"nadie\",\"password\":\"mala\"}";
		for (int i = 0; i < 10; i++) {
			assertThat(llamar(HttpMethod.POST, "/api/v1/auth/login", cuerpo).getStatus()).isEqualTo(401);
		}
		assertThat(llamar(HttpMethod.POST, "/api/v1/auth/login", cuerpo).getStatus()).isEqualTo(429);
	}
}
