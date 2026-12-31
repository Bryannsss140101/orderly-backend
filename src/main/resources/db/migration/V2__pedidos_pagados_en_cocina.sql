-- Un pedido puede cobrarse antes de que cocina lo termine; esta marca lo mantiene en su pantalla.
ALTER TABLE pedidos ADD COLUMN pendiente_cocina BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX idx_pedidos_pendiente_cocina ON pedidos(local_id) WHERE pendiente_cocina;
