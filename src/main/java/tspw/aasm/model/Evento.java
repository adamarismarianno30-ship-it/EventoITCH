package tspw.aasm.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.util.List;
import jakarta.persistence.Transient;

@Entity
@Table(name = "evento")
public class Evento {

    public enum EstadoEvento {
        PROGRAMADO,
        EN_RIESGO,
        MANTENIDO,
        REPROGRAMADO,
        CAMBIO_UBICACION,
        CANCELADO,
        FINALIZADO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idEvento")
    private Integer idEvento;

    @Column(name = "titulo", nullable = false, length = 180)
    private String titulo;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;

    @ManyToOne
    @JoinColumn(name = "idCategoria", nullable = false)
    private Categoria categoria;

    @ManyToOne
    @JoinColumn(name = "idEspacio", nullable = false)
    private Espacio espacio;

    @Column(name = "organizador", nullable = false, length = 150)
    private String organizador;

    @Column(name = "cupoMaximo", nullable = false)
    private Integer cupoMaximo;

    @Column(name = "porcentajeAsistencia", nullable = false)
    private java.math.BigDecimal porcentajeAsistencia = new java.math.BigDecimal("80.00");

    @Column(name = "esAlAireLibre", nullable = false)
    private Boolean esAlAireLibre = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoEvento estado = EstadoEvento.PROGRAMADO;

    // 1 = activo, 0 = inactivo. El registro no se elimina físicamente
    @Column(name = "estatus", nullable = false)
    private Integer estatus = 1;
    
 // Datos temporales para mostrar el resumen de códigos QR.
    @Transient
    private Integer inscritosQR = 0;

    @Transient
    private Integer enEsperaQR = 0;

    @Transient
    private List<Agenda> agendasQR;

    public Integer getInscritosQR() {
		return inscritosQR;
	}

	public void setInscritosQR(Integer inscritosQR) {
		this.inscritosQR = inscritosQR;
	}

	public Integer getEnEsperaQR() {
		return enEsperaQR;
	}

	public void setEnEsperaQR(Integer enEsperaQR) {
		this.enEsperaQR = enEsperaQR;
	}

	public List<Agenda> getAgendasQR() {
		return agendasQR;
	}

	public void setAgendasQR(List<Agenda> agendasQR) {
		this.agendasQR = agendasQR;
	}

	@PrePersist
    public void antesDeGuardar() {
        if (estado == null) estado = EstadoEvento.PROGRAMADO;
        if (esAlAireLibre == null) esAlAireLibre = false;
        if (estatus == null) estatus = 1;
    }

	public Integer getIdEvento() {
		return idEvento;
	}

	public void setIdEvento(Integer idEvento) {
		this.idEvento = idEvento;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public Categoria getCategoria() {
		return categoria;
	}

	public void setCategoria(Categoria categoria) {
		this.categoria = categoria;
	}

	public Espacio getEspacio() {
		return espacio;
	}

	public void setEspacio(Espacio espacio) {
		this.espacio = espacio;
	}

	public String getOrganizador() {
		return organizador;
	}

	public void setOrganizador(String organizador) {
		this.organizador = organizador;
	}

	public Integer getCupoMaximo() {
		return cupoMaximo;
	}

	public void setCupoMaximo(Integer cupoMaximo) {
		this.cupoMaximo = cupoMaximo;
	}

    public java.math.BigDecimal getPorcentajeAsistencia() { return porcentajeAsistencia; }
    public void setPorcentajeAsistencia(java.math.BigDecimal porcentajeAsistencia) { this.porcentajeAsistencia = porcentajeAsistencia; }

	public Boolean getEsAlAireLibre() {
		return esAlAireLibre;
	}

	public void setEsAlAireLibre(Boolean esAlAireLibre) {
		this.esAlAireLibre = esAlAireLibre;
	}

	public EstadoEvento getEstado() {
		return estado;
	}

	public void setEstado(EstadoEvento estado) {
		this.estado = estado;
	}

	public Integer getEstatus() {
		return estatus;
	}

	public void setEstatus(Integer estatus) {
		this.estatus = estatus;
	}

	@Override
	public String toString() {
		return "Evento [idEvento=" + idEvento + ", titulo=" + titulo + ", descripcion=" + descripcion + ", categoria="
				+ categoria + ", espacio=" + espacio + ", organizador=" + organizador + ", cupoMaximo=" + cupoMaximo + ", porcentajeAsistencia=" + porcentajeAsistencia
				+ ", esAlAireLibre=" + esAlAireLibre + ", estado=" + estado + ", estatus=" + estatus + "]";
	}

    
}
