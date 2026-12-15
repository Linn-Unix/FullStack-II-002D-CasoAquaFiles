package cl.aquachile.aquafiles.entity;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

// Entrevista agendada en Google Calendar: guarda el id del evento, la fecha, los invitados y el enlace de Meet.
@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidato_id", nullable = false, unique = true)
    private Candidato candidato;

    @Column(name = "evento_id", nullable = false, length = 255)
    private String eventoId;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(name = "duracion_minutos", nullable = false)
    private int duracionMinutos;

    // Correos de los invitados, separados por coma.
    @Column(nullable = false, length = 1000)
    private String participantes;

    @Column(name = "url_meet", length = 500)
    private String urlMeet;

    @Column(name = "url_evento", length = 500)
    private String urlEvento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado;

    @Column(name = "creada_por", nullable = false, length = 50)
    private String creadaPor;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_modificacion", nullable = false)
    private LocalDateTime fechaModificacion;

    protected Reserva() {
    }

    public Reserva(Candidato candidato, String eventoId, LocalDateTime inicio, int duracionMinutos,
                   List<String> participantes, String urlMeet, String urlEvento, String creadaPor) {
        this.candidato = candidato;
        this.eventoId = eventoId;
        this.inicio = inicio;
        this.duracionMinutos = duracionMinutos;
        setParticipantes(participantes);
        this.urlMeet = urlMeet;
        this.urlEvento = urlEvento;
        this.estado = EstadoReserva.AGENDADA;
        this.creadaPor = creadaPor;
    }

    @PrePersist
    void alCrear() {
        fechaCreacion = LocalDateTime.now();
        fechaModificacion = fechaCreacion;
    }

    @PreUpdate
    void alModificar() {
        fechaModificacion = LocalDateTime.now();
    }

    // Reprogramar mantiene el mismo evento de Google y cambia la fecha (y, si se envían, los invitados).
    public void reprogramar(LocalDateTime nuevoInicio, List<String> nuevosParticipantes, String nuevaUrlMeet) {
        this.inicio = nuevoInicio;
        if (nuevosParticipantes != null && !nuevosParticipantes.isEmpty()) {
            setParticipantes(nuevosParticipantes);
        }
        if (nuevaUrlMeet != null && !nuevaUrlMeet.isBlank()) {
            this.urlMeet = nuevaUrlMeet;
        }
        this.estado = EstadoReserva.REPROGRAMADA;
    }

    private void setParticipantes(List<String> correos) {
        this.participantes = String.join(",", correos.stream().map(String::trim).map(String::toLowerCase).distinct().toList());
    }

    public Long getId() { return id; }
    public Candidato getCandidato() { return candidato; }
    public String getEventoId() { return eventoId; }
    public LocalDateTime getInicio() { return inicio; }
    public int getDuracionMinutos() { return duracionMinutos; }
    public List<String> getParticipantes() {
        return participantes == null || participantes.isBlank() ? List.of() : Arrays.asList(participantes.split(","));
    }
    public String getUrlMeet() { return urlMeet; }
    public String getUrlEvento() { return urlEvento; }
    public EstadoReserva getEstado() { return estado; }
    public String getCreadaPor() { return creadaPor; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getFechaModificacion() { return fechaModificacion; }
}
