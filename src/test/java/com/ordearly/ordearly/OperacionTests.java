package com.ordearly.ordearly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OperacionTests extends ApiTests {

	@Test
	void quitarUnProductoAjustaTotalYStock() throws Exception {
		entrar();
		long gaseosa = producto("ESTANTE", "5");
		long plato = producto("COCINA", "null");
		JsonNode pedido = leer(llamar(POST, "/api/v1/pedidos", """
				{"tipo":"PARA_LLEVAR","items":[{"productoId":%d,"cantidad":3,"paraLlevar":true},{"productoId":%d,"cantidad":1,"paraLlevar":true}]}
				""".formatted(gaseosa, plato)));
		String ruta = "/api/v1/pedidos/" + pedido.get("id").asLong() + "/items/";
		long lineaGaseosa = pedido.get("items").get(0).get("id").asLong();
		long lineaPlato = pedido.get("items").get(1).get("id").asLong();

		assertThat(codigo(PATCH, ruta + lineaGaseosa, "{\"cantidad\":3}")).isEqualTo(400);
		JsonNode menos = leer(llamar(PATCH, ruta + lineaGaseosa, "{\"cantidad\":1}"));
		assertThat(menos.get("total").asDouble()).isEqualTo(20);
		assertThat(leer(llamar(GET, "/api/v1/productos/" + gaseosa, null)).get("stock").asInt()).isEqualTo(4);
		assertThat(leer(llamar(PATCH, ruta + lineaPlato, "{\"cantidad\":0}")).get("items").size()).isEqualTo(1);
		assertThat(codigo(PATCH, ruta + lineaGaseosa, "{\"cantidad\":0}")).isEqualTo(409);
	}

	@Test
	void anularUnCobroLoSacaDeCajaYReabreElPedido() throws Exception {
		entrar();
		long mesa = mesa();
		long pedido = pedidoEnMesa(mesa, producto("COCINA", "null"));
		pagar(pedido);
		String anular = "/api/v1/pedidos/" + pedido + "/anular-cobro";
		assertThat(codigo(POST, anular, "{\"motivo\":\" \"}")).isEqualTo(400);
		JsonNode reabierto = leer(llamar(POST, anular, "{\"motivo\":\"Era Yape\"}"));
		assertThat(reabierto.get("estado").asString()).isEqualTo("PENDIENTE");
		assertThat(leer(llamar(GET, "/api/v1/mesas/" + mesa, null)).get("estado").asString()).isEqualTo("OCUPADA");
		assertThat(leer(llamar(GET, "/api/v1/caja/actual", null)).get("totalPagos").asDouble()).isZero();
		assertThat(leer(llamar(GET, "/api/v1/caja/actual/pagos", null)).get("content").size()).isZero();
		JsonNode anulaciones = leer(llamar(GET, "/api/v1/caja/actual/anulaciones", null));
		assertThat(anulaciones.get(0).get("motivo").asString()).isEqualTo("Era Yape");
		assertThat(anulaciones.get(0).get("anuladoPor").asString()).isEqualTo(admin);
		assertThat(codigo(POST, anular, "{\"motivo\":\"otra vez\"}")).isEqualTo(409);

		assertThat(pagar(pedido)).isEqualTo("PAGADO");
		assertThat(leer(llamar(POST, "/api/v1/caja/cerrar", "{\"montoContado\":10}")).get("descuadre").asDouble()).isZero();
		assertThat(codigo(POST, anular, "{\"motivo\":\"tarde\"}")).isEqualTo(409);
	}

	@Test
	void noAnulaSiLaMesaYaTieneOtroPedido() throws Exception {
		entrar();
		long mesa = mesa();
		long plato = producto("COCINA", "null");
		long primero = pedidoEnMesa(mesa, plato);
		pagar(primero);
		pedidoEnMesa(mesa, plato);
		assertThat(codigo(POST, "/api/v1/pedidos/" + primero + "/anular-cobro", "{\"motivo\":\"error\"}")).isEqualTo(409);
	}

	@Test
	void protegeMesasYCierreConPedidosAbiertos() throws Exception {
		entrar();
		long mesa = mesa();
		long pedido = pedidoEnMesa(mesa, producto("COCINA", "null"));
		assertThat(codigo(PATCH, "/api/v1/mesas/" + mesa + "/estado", "{\"estado\":\"LIBRE\"}")).isEqualTo(409);
		assertThat(codigo(POST, "/api/v1/caja/cerrar", "{\"montoContado\":0}")).isEqualTo(409);
		assertThat(estado(pedido, "CANCELADO").getStatus()).isEqualTo(200);
		assertThat(codigo(POST, "/api/v1/caja/cerrar", "{\"montoContado\":0}")).isEqualTo(200);
		assertThat(codigo(POST, "/api/v1/pedidos", """
				{"tipo":"SALON","mesaId":%d,"items":[{"productoId":%d,"cantidad":1,"paraLlevar":false}]}
				""".formatted(mesa, producto("COCINA", "null")))).isEqualTo(409);
	}

	@Test
	void cambiarLaClaveCierraLasSesionesAnteriores() throws Exception {
		entrar();
		String anterior = token;
		assertThat(codigo(PUT, "/api/v1/auth/clave", "{\"actual\":\"mala\",\"nueva\":\"otra-clave-larga\"}")).isEqualTo(400);
		assertThat(codigo(PUT, "/api/v1/auth/clave", "{\"actual\":\"clave-de-prueba\",\"nueva\":\"corta1\"}")).isEqualTo(400);
		String nuevo = leer(llamar(PUT, "/api/v1/auth/clave",
				"{\"actual\":\"clave-de-prueba\",\"nueva\":\"otra-clave-larga\"}")).get("token").asString();
		assertThat(codigo(GET, "/api/v1/auth/me", null)).isEqualTo(401);
		token = nuevo;
		assertThat(codigo(GET, "/api/v1/auth/me", null)).isEqualTo(200);
		assertThat(token).isNotEqualTo(anterior);
	}

	@Test
	void elAdminDaClaveNuevaASuPersonalYElMozoNoAnula() throws Exception {
		entrar();
		long pedido = pedidoEnMesa(mesa(), producto("COCINA", "null"));
		pagar(pedido);
		String mozo = "mozo-" + UUID.randomUUID();
		long id = leer(llamar(POST, "/api/v1/auth/register", """
				{"nombre":"Luis","username":"%s","password":"demo-123","rol":"MOZO","localId":%d}
				""".formatted(mozo, local))).get("id").asLong();
		assertThat(codigo(PUT, "/api/v1/usuarios/" + id + "/clave", "{\"nueva\":\"nueva-456\"}")).isEqualTo(200);
		assertThat(entrarComo(mozo, "demo-123")).isEqualTo(401);
		assertThat(entrarComo(mozo, "nueva-456")).isEqualTo(200);
		assertThat(codigo(POST, "/api/v1/pedidos/" + pedido + "/anular-cobro", "{\"motivo\":\"x\"}")).isEqualTo(403);
		assertThat(codigo(PUT, "/api/v1/usuarios/" + id + "/clave", "{\"nueva\":\"nueva-789\"}")).isEqualTo(403);

		entrar();
		assertThat(codigo(PUT, "/api/v1/usuarios/" + id + "/clave", "{\"nueva\":\"nueva-789\"}")).isEqualTo(404);
	}

	@Test
	void recuperarExigeElCodigoYSoloSirveAlAdministrador() throws Exception {
		entrar();
		token = null;
		String cuerpo = "{\"username\":\"%s\",\"codigo\":\"%s\",\"nueva\":\"clave-recuperada\"}";
		assertThat(codigo(POST, "/api/v1/auth/recuperar", cuerpo.formatted(admin, "codigo-equivocado"))).isEqualTo(403);
		assertThat(codigo(POST, "/api/v1/auth/recuperar", cuerpo.formatted(admin, "codigo-de-rescate"))).isEqualTo(200);
		assertThat(entrarComo(admin, "clave-recuperada")).isEqualTo(200);
	}

	@Test
	void elSalonVeLoPorCobrarYLoPagadoQueCocinaNoTermino() throws Exception {
		entrar();
		long plato = producto("COCINA", "null");
		long pendiente = pedido(plato);
		long listo = pedido(plato);
		estado(listo, "LISTO");
		long pagadoEnCocina = pedido(plato);
		pagar(pagadoEnCocina);
		long cancelado = pedido(plato);
		estado(cancelado, "CANCELADO");
		long terminado = pedido(plato);
		estado(terminado, "LISTO");
		pagar(terminado);
		JsonNode enCurso = leer(llamar(GET, "/api/v1/pedidos/en-curso", null));
		assertThat(enCurso.valueStream().map(item -> item.get("id").asLong()))
				.containsExactlyInAnyOrder(pendiente, listo, pagadoEnCocina);
	}

	@Test
	void elHistorialDeCajaSeparaElEfectivo() throws Exception {
		entrar();
		long plato = producto("COCINA", "null");
		pagar(pedido(plato));
		assertThat(codigo(POST, "/api/v1/pedidos/" + pedido(plato) + "/pagar",
				"{\"pagos\":[{\"metodoPago\":\"YAPE\",\"monto\":7},{\"metodoPago\":\"EFECTIVO\",\"monto\":3}]}")).isEqualTo(200);
		long anulado = pedido(plato);
		pagar(anulado);
		assertThat(codigo(POST, "/api/v1/pedidos/" + anulado + "/anular-cobro", "{\"motivo\":\"error\"}")).isEqualTo(200);
		assertThat(estado(anulado, "CANCELADO").getStatus()).isEqualTo(200);
		llamar(POST, "/api/v1/caja/gastos", "{\"concepto\":\"Hielo\",\"monto\":4,\"metodoPago\":\"EFECTIVO\"}");
		llamar(POST, "/api/v1/caja/gastos", "{\"concepto\":\"Gas\",\"monto\":5,\"metodoPago\":\"YAPE\"}");
		assertThat(leer(llamar(POST, "/api/v1/caja/cerrar", "{\"montoContado\":9}")).get("descuadre").asDouble()).isZero();
		JsonNode turno = leer(llamar(GET, "/api/v1/caja/historial", null)).get("content").get(0);
		assertThat(turno.get("totalPagos").asDouble()).isEqualTo(20);
		assertThat(turno.get("pagosEfectivo").asDouble()).isEqualTo(13);
		assertThat(turno.get("totalGastos").asDouble()).isEqualTo(9);
		assertThat(turno.get("gastosEfectivo").asDouble()).isEqualTo(4);
	}

	@Test
	void elCatalogoCompletoTraeElStockDeCadaProducto() throws Exception {
		entrar();
		long gaseosa = producto("ESTANTE", "5");
		long plato = producto("COCINA", "null");
		llamar(PATCH, "/api/v1/productos/" + plato + "/estado", "{\"disponible\":false}");
		JsonNode todos = leer(llamar(GET, "/api/v1/productos/admin", null));
		assertThat(todos.size()).isEqualTo(2);
		for (JsonNode producto : todos) {
			boolean esGaseosa = producto.get("id").asLong() == gaseosa;
			assertThat(producto.get("disponible").asBoolean()).isEqualTo(esGaseosa);
			assertThat(producto.get("stock").isNull()).isEqualTo(!esGaseosa);
		}
		assertThat(leer(llamar(GET, "/api/v1/productos", null)).size()).isEqualTo(1);
	}

	private int codigo(org.springframework.http.HttpMethod metodo, String ruta, String cuerpo) throws Exception {
		return llamar(metodo, ruta, cuerpo).getStatus();
	}

	private int entrarComo(String usuario, String clave) throws Exception {
		token = null;
		var respuesta = llamar(POST, "/api/v1/auth/login",
				"{\"username\":\"%s\",\"password\":\"%s\"}".formatted(usuario, clave));
		if (respuesta.getStatus() == 200) token = leer(respuesta).get("token").asString();
		return respuesta.getStatus();
	}

	private long mesa() throws Exception {
		return leer(llamar(POST, "/api/v1/mesas", "{\"numero\":1,\"capacidad\":4,\"zona\":\"SALON\"}")).get("id").asLong();
	}

	private long pedidoEnMesa(long mesa, long producto) throws Exception {
		return leer(llamar(POST, "/api/v1/pedidos", """
				{"tipo":"SALON","mesaId":%d,"items":[{"productoId":%d,"cantidad":1,"paraLlevar":false}]}
				""".formatted(mesa, producto))).get("id").asLong();
	}
}
