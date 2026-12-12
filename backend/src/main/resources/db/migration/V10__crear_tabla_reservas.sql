-- Reservas de entrevista en Google Calendar con enlace de Google Meet.
-- Cada candidato tiene una sola reserva vigente; reprogramar actualiza la misma fila.
CREATE TABLE reservas (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidato_id       BIGINT       NOT NULL UNIQUE,
    evento_id          VARCHAR(255) NOT NULL,
    inicio             TIMESTAMP    NOT NULL,
    duracion_minutos   INT          NOT NULL,
    participantes      VARCHAR(1000) NOT NULL,
    url_meet           VARCHAR(500),
    url_evento         VARCHAR(500),
    estado             VARCHAR(20)  NOT NULL,
    creada_por         VARCHAR(50)  NOT NULL,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reservas_candidato FOREIGN KEY (candidato_id) REFERENCES candidatos (id)
);
