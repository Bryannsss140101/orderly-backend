package com.ordearly.ordearly.caja.domain;

import org.springframework.data.repository.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PagoRepository extends Repository<Pago, Long> {
    Pago save(Pago pago);
    Page<Pago> findByJornadaCajaIdAndAnuladoEnIsNullOrderByFechaHoraDesc(Long jornadaCajaId, Pageable pageable);
    List<Pago> findByJornadaCajaIdAndAnuladoEnIsNotNullOrderByAnuladoEnDesc(Long jornadaCajaId);
    List<Pago> findByPedidoIdAndAnuladoEnIsNull(Long pedidoId);
    /** Por turno: id, total y cuánto de ese total fue en efectivo. */
    @Query("select pago.jornadaCaja.id, sum(pago.monto),"
            + " sum(case when pago.metodoPago = com.ordearly.ordearly.caja.domain.MetodoPagoCaja.EFECTIVO then pago.monto else 0 end)"
            + " from Pago pago where pago.jornadaCaja.id in :jornadaIds and pago.anuladoEn is null group by pago.jornadaCaja.id")
    List<Object[]> totalesPorJornadas(@Param("jornadaIds") List<Long> jornadaIds);
}
