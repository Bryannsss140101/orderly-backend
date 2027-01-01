package com.ordearly.ordearly.caja.domain;

import org.springframework.data.repository.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface GastoCajaRepository extends Repository<GastoCaja, Long> {
    GastoCaja save(GastoCaja gasto);
    Page<GastoCaja> findByJornadaCajaIdOrderByFechaHoraDesc(Long jornadaCajaId, Pageable pageable);
    /** Por turno: id, total y cuánto de ese total fue en efectivo. */
    @Query("select gasto.jornadaCaja.id, sum(gasto.monto),"
            + " sum(case when gasto.metodoPago = com.ordearly.ordearly.caja.domain.MetodoGastoCaja.EFECTIVO then gasto.monto else 0 end)"
            + " from GastoCaja gasto where gasto.jornadaCaja.id in :jornadaIds group by gasto.jornadaCaja.id")
    List<Object[]> totalesPorJornadas(@Param("jornadaIds") List<Long> jornadaIds);
}
