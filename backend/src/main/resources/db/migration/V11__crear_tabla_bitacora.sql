CREATE TABLE bitacora (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidato_id BIGINT NOT NULL,
    accion VARCHAR(30) NOT NULL,
    estado_anterior VARCHAR(20),
    estado_nuevo VARCHAR(20),
    usuario_responsable VARCHAR(120) NOT NULL,
    comentario VARCHAR(2000),
    fecha DATETIME NOT NULL,
    CONSTRAINT fk_bitacora_candidato
        FOREIGN KEY (candidato_id) REFERENCES candidatos (id)
);

CREATE INDEX idx_bitacora_candidato_fecha ON bitacora (candidato_id, fecha);
