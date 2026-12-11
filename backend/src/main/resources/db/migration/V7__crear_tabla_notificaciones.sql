CREATE TABLE notificaciones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    destinatario VARCHAR(120) NOT NULL,
    evento VARCHAR(60) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    id_resend VARCHAR(120),
    detalle_error VARCHAR(1000),
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_notificaciones_fecha_creacion
    ON notificaciones (fecha_creacion);
