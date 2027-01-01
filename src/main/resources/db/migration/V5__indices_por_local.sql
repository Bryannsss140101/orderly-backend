-- Todas las consultas filtran por local o por turno: estos índices las acompañan.
CREATE INDEX idx_pedidos_local_creado ON pedidos(local_id, creado_en);
CREATE INDEX idx_jornadas_local_apertura ON jornadas_caja(local_id, fecha_hora_apertura);

-- Ninguna consulta los usa y cada venta tenía que actualizarlos.
DROP INDEX idx_pedidos_estado;
DROP INDEX idx_pedidos_creado;
DROP INDEX idx_pedidos_estado_creado;
DROP INDEX idx_jornadas_estado;
DROP INDEX idx_jornadas_apertura;
DROP INDEX idx_pagos_metodo_fecha;
DROP INDEX idx_gastos_metodo_fecha;
-- La restricción única (empresa_id, nombre) ya cubre esta búsqueda.
DROP INDEX idx_locales_empresa;
