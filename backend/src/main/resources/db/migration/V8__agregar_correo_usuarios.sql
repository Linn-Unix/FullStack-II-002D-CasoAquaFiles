ALTER TABLE usuarios
    ADD COLUMN correo VARCHAR(120) NULL;

UPDATE usuarios
SET correo = CASE usuario
    WHEN 'analista' THEN 'rosa.martinez.eft@aquachile.cl'
    WHEN 'evaluador' THEN 'luis.herrera.eft@aquachile.cl'
    WHEN 'evaluadora' THEN 'andrea.vidal.eft@aquachile.cl'
    ELSE CONCAT(usuario, '@aquachile.cl')
END
WHERE correo IS NULL;

ALTER TABLE usuarios
    ADD CONSTRAINT uk_usuarios_correo UNIQUE (correo);
