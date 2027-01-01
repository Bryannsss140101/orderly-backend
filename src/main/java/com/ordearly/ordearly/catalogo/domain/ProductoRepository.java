package com.ordearly.ordearly.catalogo.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByEmpresaIdOrderByCategoriaAscNombreAsc(Long empresaId);
    Optional<Producto> findByIdAndEmpresaId(Long id, Long empresaId);
}
