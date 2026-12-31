package com.ordearly.ordearly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Cada prueba registra su propia empresa y deshace sus cambios al terminar. */
@SpringBootTest(properties = {"app.registro.codigo=codigo-de-prueba", "app.recuperacion.codigo=codigo-de-rescate"})
@AutoConfigureMockMvc
@Transactional
abstract class ApiTests {
	@Autowired private MockMvc mvc;
	@Autowired private ObjectMapper json;
	private String ip;
	protected String token;
	protected String admin;
	protected long local;

	@BeforeEach
	void ipPropia() {
		ip = "test-" + UUID.randomUUID();
	}

	protected void entrar() throws Exception {
		JsonNode sesion = leer(registrar("codigo-de-prueba"));
		token = sesion.get("token").asString();
		admin = sesion.get("username").asString();
		local = sesion.get("localId").asLong();
		assertThat(llamar(HttpMethod.POST, "/api/v1/caja/abrir", "{\"montoApertura\":0}").getStatus()).isEqualTo(201);
	}

	protected MockHttpServletResponse registrar(String codigo) throws Exception {
		return llamar(HttpMethod.POST, "/api/v1/auth/registro-empresa", """
				{"empresa":"Prueba","local":"Centro","nombre":"Ana","username":"%s","password":"clave-de-prueba","codigo":%s}
				""".formatted(UUID.randomUUID(), codigo == null ? "null" : "\"" + codigo + "\""));
	}

	protected long producto(String area, String stock) throws Exception {
		return leer(llamar(HttpMethod.POST, "/api/v1/productos", """
				{"nombre":"%s","categoria":"Carta","area":"%s","precioVenta":10,"cargoEnvase":0,"stock":%s}
				""".formatted(UUID.randomUUID(), area, stock))).get("id").asLong();
	}

	protected long pedido(long producto) throws Exception {
		return leer(llamar(HttpMethod.POST, "/api/v1/pedidos", """
				{"tipo":"PARA_LLEVAR","items":[{"productoId":%d,"cantidad":1,"paraLlevar":true}]}
				""".formatted(producto))).get("id").asLong();
	}

	protected String pagar(long pedido) throws Exception {
		return leer(llamar(HttpMethod.POST, "/api/v1/pedidos/" + pedido + "/pagar",
				"{\"pagos\":[{\"metodoPago\":\"EFECTIVO\",\"monto\":10}]}")).get("estado").asString();
	}

	protected MockHttpServletResponse estado(long pedido, String estado) throws Exception {
		return llamar(HttpMethod.PATCH, "/api/v1/pedidos/" + pedido + "/estado", "{\"estado\":\"" + estado + "\"}");
	}

	protected JsonNode leer(MockHttpServletResponse respuesta) throws Exception {
		return json.readTree(respuesta.getContentAsByteArray());
	}

	protected MockHttpServletResponse llamar(HttpMethod metodo, String ruta, String cuerpo) throws Exception {
		var peticion = request(metodo, ruta).with(r -> { r.setRemoteAddr(ip); return r; });
		if (token != null) peticion.header("Authorization", "Bearer " + token).header("X-Local-Id", local);
		if (cuerpo != null) peticion.contentType("application/json").content(cuerpo);
		return mvc.perform(peticion).andReturn().getResponse();
	}
}
