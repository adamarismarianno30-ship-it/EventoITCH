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
import jakarta.persistence.Transient;

@Entity
@Table(name = "inscripcion")
public class Inscripcion {

	public enum EstadoInscripcion {
	    PENDIENTE,
	    INSCRITO,
	    EN_LISTA_ESPERA,
	    RECHAZADO,
	    CANCELADO
	}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idInscripcion")
    private Integer idInscripcion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idEvento", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @Column(name = "fechaInscripcion", nullable = false)
    private LocalDateTime fechaInscripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoInscripcion estado = EstadoInscripcion.INSCRITO;

    @Transient
    private Integer diasProgramados = 0;

    @Transient
    private Integer diasAsistidos = 0;

    @PrePersist
    public void antesDeGuardar() {
        if (fechaInscripcion == null) fechaInscripcion = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        if (estado == null) estado = EstadoInscripcion.INSCRITO;
    }

	public Integer getIdInscripcion() {
		return idInscripcion;
	}

	public void setIdInscripcion(Integer idInscripcion) {
		this.idInscripcion = idInscripcion;
	}

	public Evento getEvento() {
		return evento;
	}

	public void setEvento(Evento evento) {
		this.evento = evento;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public LocalDateTime getFechaInscripcion() {
		return fechaInscripcion;
	}

	public void setFechaInscripcion(LocalDateTime fechaInscripcion) {
		this.fechaInscripcion = fechaInscripcion;
	}

	public EstadoInscripcion getEstado() {
		return estado;
	}

	public void setEstado(EstadoInscripcion estado) {
		this.estado = estado;
	}

	public Integer getDiasProgramados() {
		return diasProgramados;
	}

	public void setDiasProgramados(Integer diasProgramados) {
		this.diasProgramados = diasProgramados;
	}

	public Integer getDiasAsistidos() {
		return diasAsistidos;
	}

	public void setDiasAsistidos(Integer diasAsistidos) {
		this.diasAsistidos = diasAsistidos;
	}

	@Override
	public String toString() {
		return "Inscripcion [idInscripcion=" + idInscripcion + ", evento=" + evento + ", usuario=" + usuario
				+ ", fechaInscripcion=" + fechaInscripcion + ", estado=" + estado + ", diasProgramados="
				+ diasProgramados + ", diasAsistidos=" + diasAsistidos + "]";
	}

}
