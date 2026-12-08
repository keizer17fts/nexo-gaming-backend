ALTER TABLE productos ADD COLUMN modelo VARCHAR(80);
ALTER TABLE productos ADD COLUMN color VARCHAR(60);
ALTER TABLE productos ADD COLUMN color_hex VARCHAR(7);
ALTER TABLE productos ADD COLUMN galeria VARCHAR(4000);
ALTER TABLE productos ADD COLUMN especificaciones VARCHAR(4000);
ALTER TABLE productos ADD COLUMN fuente VARCHAR(500);
CREATE INDEX idx_producto_modelo ON productos(marca, modelo);
