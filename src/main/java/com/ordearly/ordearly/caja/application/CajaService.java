package com.ordearly.ordearly.caja.application;

import com.ordearly.ordearly.caja.domain.*;
import com.ordearly.ordearly.caja.dto.*;
import com.ordearly.ordearly.pedidos.domain.EstadoPedido;
import com.ordearly.ordearly.pedidos.domain.Pedido;
import com.ordearly.ordearly.pedidos.domain.PedidoRepository;
import com.ordearly.ordearly.local.domain.Local;
import com.ordearly.ordearly.pedidos.dto.PagoParcialRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CajaService {
    private final JornadaCajaRepository jornadaCajaRepository;
    private final PagoRepository pagoRepository;
    private final GastoCajaRepository gastoCajaRepository;
    private final PedidoRepository pedidoRepository;

    public CajaService(JornadaCajaRepository jornadaCajaRepository, PagoRepository pagoRepository,
            GastoCajaRepository gastoCajaRepository, PedidoRepository pedidoRepository) {
        this.jornadaCajaRepository = jornadaCajaRepository;
        this.pagoRepository = pagoRepository;
        this.gastoCajaRepository = gastoCajaRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional
    public JornadaCajaResponse abrirJornada(Local local, AbrirJornadaRequest request) {
        if (jornadaCajaRepository.existsByLocalIdAndEstado(local.getId(), EstadoJornada.ABIERTA)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una jornada de caja abierta");
        }
        LocalDateTime ahora = LocalDateTime.now();
        JornadaCaja jornada = new JornadaCaja(local, LocalDate.now(), request.montoApertura(), ahora);
        try {
            return JornadaCajaResponse.from(jornadaCajaRepository.saveAndFlush(jornada), TotalesTurno.CERO, TotalesTurno.CERO);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una jornada de caja abierta", exception);
        }
    }

    @Transactional(readOnly = true)
    public JornadaCajaResponse obtenerJornadaActual(Local local) {
        JornadaCaja jornada = jornadaCajaRepository.findFirstByLocalIdAndEstadoOrderByFechaHoraAperturaDesc(local.getId(), EstadoJornada.ABIERTA)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay una jornada de caja abierta"));
        return respuesta(jornada);
    }

    @Transactional(readOnly = true)
    public Page<JornadaCajaResponse> listarJornadas(Local local, Pageable pageable) {
        Pageable limitado = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 100),
                Sort.by(Sort.Direction.DESC, "fechaHoraApertura"));
        Page<JornadaCaja> jornadas = jornadaCajaRepository.findAllByLocalIdOrderByFechaHoraAperturaDesc(local.getId(), limitado);
        List<Long> ids = jornadas.getContent().stream().map(JornadaCaja::getId).toList();
        Map<Long, TotalesTurno> pagosPorJornada = agruparTotales(pagoRepository.totalesPorJornadas(ids));
        Map<Long, TotalesTurno> gastosPorJornada = agruparTotales(gastoCajaRepository.totalesPorJornadas(ids));
        return jornadas.map(jornada -> JornadaCajaResponse.from(jornada,
                pagosPorJornada.getOrDefault(jornada.getId(), TotalesTurno.CERO),
                gastosPorJornada.getOrDefault(jornada.getId(), TotalesTurno.CERO)));
    }

    @Transactional(readOnly = true)
    public Page<PagoResponse> listarPagosActuales(Local local, Pageable pageable) {
        JornadaCaja jornada = jornadaActual(local);
        return pagoRepository.findByJornadaCajaIdAndAnuladoEnIsNullOrderByFechaHoraDesc(jornada.getId(), limitar(pageable))
                .map(PagoResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<GastoCajaResponse> listarGastosActuales(Local local, Pageable pageable) {
        JornadaCaja jornada = jornadaActual(local);
        return gastoCajaRepository.findByJornadaCajaIdOrderByFechaHoraDesc(jornada.getId(), limitar(pageable))
                .map(GastoCajaResponse::from);
    }

    @Transactional
    public JornadaCajaResponse registrarGasto(Local local, RegistrarGastoRequest request) {
        JornadaCaja jornada = jornadaAbiertaParaEscritura(local.getId(), HttpStatus.NOT_FOUND, "No hay una jornada de caja abierta");
        GastoCaja gasto = new GastoCaja(jornada, request.concepto().trim(), request.monto(),
                request.metodoPago(), LocalDateTime.now());
        gastoCajaRepository.save(gasto);
        return respuesta(jornada);
    }

    @Transactional
    public void registrarPagosPedido(Pedido pedido, List<PagoParcialRequest> pagos) {
        JornadaCaja jornada = jornadaAbiertaParaEscritura(pedido.getLocal().getId(), HttpStatus.BAD_REQUEST,
                "Debe abrir una jornada de caja antes de cobrar un pedido");
        for (PagoParcialRequest detallePago : pagos) {
            Pago pago = new Pago(pedido, jornada, detallePago.metodoPago(), detallePago.monto(), LocalDateTime.now());
            pagoRepository.save(pago);
        }
    }

    @Transactional(readOnly = true)
    public List<AnulacionResponse> listarAnulacionesActuales(Local local) {
        return pagoRepository.findByJornadaCajaIdAndAnuladoEnIsNotNullOrderByAnuladoEnDesc(jornadaActual(local).getId())
                .stream().map(AnulacionResponse::from).toList();
    }

    /** Los pedidos se toman con la caja abierta; así no puede cerrarse justo mientras entra uno. */
    @Transactional
    public void exigirCajaAbierta(Local local) {
        jornadaCajaRepository.findForShareByLocalIdAndEstado(local.getId(), EstadoJornada.ABIERTA)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Abre la caja antes de tomar pedidos"));
    }

    @Transactional
    public void anularPagosPedido(Pedido pedido, String usuario, String motivo) {
        JornadaCaja jornada = jornadaAbiertaParaEscritura(pedido.getLocal().getId(), HttpStatus.CONFLICT,
                "La caja está cerrada: ya no se puede anular este cobro");
        List<Pago> pagos = pagoRepository.findByPedidoIdAndAnuladoEnIsNull(pedido.getId());
        if (pagos.isEmpty() || pagos.stream().anyMatch(pago -> !pago.getJornadaCaja().getId().equals(jornada.getId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden anular cobros del turno de caja abierto");
        }
        for (Pago pago : pagos) {
            pago.anular(usuario, motivo);
            pagoRepository.save(pago);
        }
    }

    @Transactional
    public JornadaCajaResponse cerrarJornada(Local local, CerrarJornadaRequest request) {
        JornadaCaja jornada = jornadaAbiertaParaEscritura(local.getId(), HttpStatus.NOT_FOUND, "No hay una jornada de caja abierta");
        long sinCobrar = pedidoRepository.countByLocalIdAndEstadoNotIn(local.getId(),
                List.of(EstadoPedido.PAGADO, EstadoPedido.CANCELADO));
        if (sinCobrar > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, (sinCobrar == 1 ? "Queda 1 pedido"
                    : "Quedan " + sinCobrar + " pedidos") + " sin cobrar. Cóbralos o cancélalos antes de cerrar la caja");
        }
        BigDecimal ventasEfectivo = totalesPagos(jornada).efectivo();
        BigDecimal egresosEfectivo = totalesGastos(jornada).efectivo();
        BigDecimal efectivoEsperado = jornada.getMontoApertura().add(ventasEfectivo).subtract(egresosEfectivo);
        jornada.setMontoContado(request.montoContado());
        jornada.setDescuadre(request.montoContado().subtract(efectivoEsperado));
        jornada.setFechaHoraCierre(LocalDateTime.now());
        jornada.setEstado(EstadoJornada.CERRADA);
        return respuesta(jornadaCajaRepository.save(jornada));
    }

    private JornadaCaja jornadaActual(Local local) {
        return jornadaCajaRepository.findFirstByLocalIdAndEstadoOrderByFechaHoraAperturaDesc(local.getId(), EstadoJornada.ABIERTA)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay una jornada de caja abierta"));
    }

    private JornadaCaja jornadaAbiertaParaEscritura(Long localId, HttpStatus status, String mensaje) {
        return jornadaCajaRepository.findForUpdateByLocalIdAndEstado(localId, EstadoJornada.ABIERTA)
                .orElseThrow(() -> new ResponseStatusException(status, mensaje));
    }

    private JornadaCajaResponse respuesta(JornadaCaja jornada) {
        return JornadaCajaResponse.from(jornada, totalesPagos(jornada), totalesGastos(jornada));
    }

    private TotalesTurno totalesPagos(JornadaCaja jornada) {
        return agruparTotales(pagoRepository.totalesPorJornadas(List.of(jornada.getId())))
                .getOrDefault(jornada.getId(), TotalesTurno.CERO);
    }

    private TotalesTurno totalesGastos(JornadaCaja jornada) {
        return agruparTotales(gastoCajaRepository.totalesPorJornadas(List.of(jornada.getId())))
                .getOrDefault(jornada.getId(), TotalesTurno.CERO);
    }

    private Pageable limitar(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 100),
                Sort.by(Sort.Direction.DESC, "fechaHora"));
    }

    private Map<Long, TotalesTurno> agruparTotales(List<Object[]> totales) {
        Map<Long, TotalesTurno> resultado = new HashMap<>();
        for (Object[] fila : totales) {
            resultado.put(((Number) fila[0]).longValue(), new TotalesTurno((BigDecimal) fila[1], (BigDecimal) fila[2]));
        }
        return resultado;
    }
}
