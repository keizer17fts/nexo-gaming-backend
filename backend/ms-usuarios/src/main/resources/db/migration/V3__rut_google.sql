-- El identificador de las cuentas antiguas se conserva para mantener sus compras.
ALTER TABLE usuarios ADD COLUMN rut VARCHAR(9);
ALTER TABLE usuarios ADD COLUMN password_local BOOLEAN NOT NULL DEFAULT TRUE;
UPDATE usuarios SET rut = run WHERE run NOT LIKE 'G%';
UPDATE usuarios SET password_local = FALSE WHERE google_sub IS NOT NULL;
CREATE UNIQUE INDEX uk_usuarios_rut ON usuarios(rut);
