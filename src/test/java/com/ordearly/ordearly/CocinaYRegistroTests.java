package com.ordearly.ordearly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = "app.registro.codigo=codigo-de-prueba")
@AutoConfigureMockMvc
@Transactional
class CocinaYRegistroTests {
	@Autowired MockMvc mvc;
	@Autowired ObjectMapper json;
	private String ip;
	private String token;
	private long local;

	@BeforeEach
	void ipPropia() {
		ip = "test-" + UUID.randomUUID();
	}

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

	private void entrar() throws Exception {
		JsonNode sesion = leer(registrar("codigo-de-prueba"));
		token = sesion.get("token").asString();
		local = sesion.get("localId").asLong();
		assertThat(llamar(HttpMethod.POST, "/api/v1/caja/abrir", "{\"montoApertura\":0}").getStatus()).isEqualTo(201);
	}

	private MockHttpServletResponse registrar(String codigo) throws Exception {
		return llamar(HttpMethod.POST, "/api/v1/auth/registro-empresa", """
				{"empresa":"Prueba","local":"Centro","nombre":"Ana","username":"%s","password":"clave-de-prueba","codigo":%s}
				""".formatted(UUID.randomUUID(), codigo == null ? "null" : "\"" + codigo + "\""));
	}

	private long producto(String area, String stock) throws Exception {
		return leer(llamar(HttpMethod.POST, "/api/v1/productos", """
				{"nombre":"%s","categoria":"Carta","area":"%s","precioVenta":10,"cargoEnvase":0,"stock":%s}
				""".formatted(UUID.randomUUID(), area, stock))).get("id").asLong();
	}

	private long pedido(long producto) throws Exception {
		return leer(llamar(HttpMethod.POST, "/api/v1/pedidos", """
				{"tipo":"PARA_LLEVAR","items":[{"productoId":%d,"cantidad":1,"paraLlevar":true}]}
				""".formatted(producto))).get("id").asLong();
	}

	private String pagar(long pedido) throws Exception {
		return leer(llamar(HttpMethod.POST, "/api/v1/pedidos/" + pedido + "/pagar",
				"{\"pagos\":[{\"metodoPago\":\"EFECTIVO\",\"monto\":10}]}")).get("estado").asString();
	}

	private MockHttpServletResponse estado(long pedido, String estado) throws Exception {
		return llamar(HttpMethod.PATCH, "/api/v1/pedidos/" + pedido + "/estado", "{\"estado\":\"" + estado + "\"}");
	}

	private JsonNode leer(MockHttpServletResponse respuesta) throws Exception {
		return json.readTree(respuesta.getContentAsByteArray());
	}

	private MockHttpServletResponse llamar(HttpMethod metodo, String ruta, String cuerpo) throws Exception {
		var peticion = request(metodo, ruta).with(r -> { r.setRemoteAddr(ip); return r; });
		if (token != null) peticion.header("Authorization", "Bearer " + token).header("X-Local-Id", local);
		if (cuerpo != null) peticion.contentType("application/json").content(cuerpo);
		return mvc.perform(peticion).andReturn().getResponse();
	}
}
