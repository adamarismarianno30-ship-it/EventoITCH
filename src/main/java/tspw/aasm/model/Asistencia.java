package tspw.aasm.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
@Table(name = "asistencia")
public class Asistencia {

    public enum MetodoValidacion { QR, MANUAL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idAsistencia")
    private Integer idAsistencia;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idInscripcion", nullable = false)
    private Inscripcion inscripcion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idEvento", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @Column(name = "fechaEvento", nullable = false)
    private LocalDate fechaEvento;

    @Column(name = "fechaHoraEntrada")
    private LocalDateTime fechaHoraEntrada;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodoValidacion", length = 20)
    private MetodoValidacion metodoValidacion;

    @Column(name = "asistio", nullable = false)
    private Boolean asistio = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idUsuarioModifico")
    private Usuario usuarioModifico;

    @Column(name = "fechaModificacion")
    private LocalDateTime fechaModificacion;

    @PrePersist
    public void antesDeGuardar() {
        if (asistio == null) asistio = false;
    }

	public Integer getIdAsistencia() {
		return idAsistencia;
	}

	public void setIdAsistencia(Integer idAsistencia) {
		this.idAsistencia = idAsistencia;
	}

	public Inscripcion getInscripcion() {
		return inscripcion;
	}

	public void setInscripcion(Inscripcion inscripcion) {
		this.inscripcion = inscripcion;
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

	public LocalDate getFechaEvento() {
		return fechaEvento;
	}

	public void setFechaEvento(LocalDate fechaEvento) {
		this.fechaEvento = fechaEvento;
	}

	public LocalDateTime getFechaHoraEntrada() {
		return fechaHoraEntrada;
	}

	public void setFechaHoraEntrada(LocalDateTime fechaHoraEntrada) {
		this.fechaHoraEntrada = fechaHoraEntrada;
	}

	public MetodoValidacion getMetodoValidacion() {
		return metodoValidacion;
	}

	public void setMetodoValidacion(MetodoValidacion metodoValidacion) {
		this.metodoValidacion = metodoValidacion;
	}

    public Usuario getUsuarioModifico() { return usuarioModifico; }
    public void setUsuarioModifico(Usuario usuarioModifico) { this.usuarioModifico = usuarioModifico; }
    public LocalDateTime getFechaModificacion() { return fechaModificacion; }
    public void setFechaModificacion(LocalDateTime fechaModificacion) { this.fechaModificacion = fechaModificacion; }

	public Boolean getAsistio() {
		return asistio;
	}

	public void setAsistio(Boolean asistio) {
		this.asistio = asistio;
	}

	@Override
	public String toString() {
		return "Asistencia [idAsistencia=" + idAsistencia + ", inscripcion=" + inscripcion + ", evento=" + evento
				+ ", usuario=" + usuario + ", fechaEvento=" + fechaEvento + ", fechaHoraEntrada=" + fechaHoraEntrada
				+ ", metodoValidacion=" + metodoValidacion + ", asistio=" + asistio + ", usuarioModifico=" + usuarioModifico + ", fechaModificacion=" + fechaModificacion + "]";
	}

   
}
