package tspw.aasm.model;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "solicitud_perfil")
public class SolicitudPerfil {

    public enum EstadoSolicitud {
        PENDIENTE, APROBADA, RECHAZADA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idSolicitudPerfil")
    private Integer idSolicitudPerfil;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfilSolicitado", nullable = false, length = 20)
    private Usuario.TipoUsuario perfilSolicitado;

    @Column(name = "motivo", length = 500)
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    @Column(name = "fechaSolicitud", nullable = false)
    private LocalDateTime fechaSolicitud;

    @Column(name = "observaciones", length = 500)
    private String observaciones;

    @PrePersist
    public void antesDeGuardar() {
        if (fechaSolicitud == null) {
            fechaSolicitud = LocalDateTime.now();
        }
        if (estado == null) {
            estado = EstadoSolicitud.PENDIENTE;
        }
    }

    public Integer getIdSolicitudPerfil() {
        return idSolicitudPerfil;
    }

    public void setIdSolicitudPerfil(Integer idSolicitudPerfil) {
        this.idSolicitudPerfil = idSolicitudPerfil;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Usuario.TipoUsuario getPerfilSolicitado() {
        return perfilSolicitado;
    }

    public void setPerfilSolicitado(Usuario.TipoUsuario perfilSolicitado) {
        this.perfilSolicitado = perfilSolicitado;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public void setEstado(EstadoSolicitud estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(LocalDateTime fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}