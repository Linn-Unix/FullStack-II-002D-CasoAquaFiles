package cl.aquachile.aquafiles.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "notificaciones")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String destinatario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private EventoNotificacion evento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoNotificacion estado;

    @Column(name = "id_resend", length = 120)
    private String idResend;

    @Column(name = "detalle_error", length = 1000)
    private String error;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    protected Notificacion() {
    }

    public Notificacion(String destinatario, EventoNotificacion evento) {
        this.destinatario = destinatario;
        this.evento = evento;
        this.estado = EstadoNotificacion.ERROR;
    }

    public void marcarEnviado(String idResend) {
        this.estado = EstadoNotificacion.ENVIADO;
        this.idResend = idResend;
        this.error = null;
    }

    public void marcarError(String error) {
        this.estado = EstadoNotificacion.ERROR;
        this.idResend = null;
        this.error = error;
    }

    @PrePersist
    void asignarFechaCreacion() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getDestinatario() { return destinatario; }
    public EventoNotificacion getEvento() { return evento; }
    public EstadoNotificacion getEstado() { return estado; }
    public String getIdResend() { return idResend; }
    public String getError() { return error; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}
