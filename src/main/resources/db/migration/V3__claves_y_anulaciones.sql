-- Al cambiar la contraseña sube la versión y las sesiones anteriores dejan de servir.
ALTER TABLE usuarios ADD COLUMN sesion_version INTEGER NOT NULL DEFAULT 0;

-- Un cobro anulado se conserva como registro, pero no suma en caja ni en reportes.
ALTER TABLE pagos ADD COLUMN anulado_en TIMESTAMP;
ALTER TABLE pagos ADD COLUMN anulado_por VARCHAR(100);
ALTER TABLE pagos ADD COLUMN motivo_anulacion VARCHAR(200);
