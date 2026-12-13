package tspw.aasm.model;

import java.time.LocalDateTime;
import java.time.ZoneId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitud_participacion")
public class SolicitudParticipacion {

    public enum EstadoSolicitud { PENDIENTE, APROBADA, RECHAZADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idSolicitudParticipacion")
    private Integer idSolicitudParticipacion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idEvento", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idDocente", nullable = false)
    private Usuario docente;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(name = "fechaSolicitud", nullable = false)
    private LocalDateTime fechaSolicitud;

    @Column(name = "fechaRespuesta")
    private LocalDateTime fechaRespuesta;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idUsuarioRevisor")
    private Usuario usuarioRevisor;

    @Column(name = "observaciones", length = 500)
    private String observaciones;

    @PrePersist
    public void antesDeGuardar() {
        if (fechaSolicitud == null) fechaSolicitud = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        if (estado == null) estado = EstadoSolicitud.PENDIENTE;
    }

    public Integer getIdSolicitudParticipacion() { return idSolicitudParticipacion; }
    public void setIdSolicitudParticipacion(Integer id) { this.idSolicitudParticipacion = id; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public Usuario getDocente() { return docente; }
    public void setDocente(Usuario docente) { this.docente = docente; }
    public EstadoSolicitud getEstado() { return estado; }
    public void setEstado(EstadoSolicitud estado) { this.estado = estado; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public LocalDateTime getFechaRespuesta() { return fechaRespuesta; }
    public void setFechaRespuesta(LocalDateTime fechaRespuesta) { this.fechaRespuesta = fechaRespuesta; }
    public Usuario getUsuarioRevisor() { return usuarioRevisor; }
    public void setUsuarioRevisor(Usuario usuarioRevisor) { this.usuarioRevisor = usuarioRevisor; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
