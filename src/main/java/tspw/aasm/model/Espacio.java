package tspw.aasm.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "espacio")
public class Espacio {

    public enum TipoEspacio {
        AULA,
        AUDITORIO,
        CANCHA,
        LABORATORIO
    }

    public enum EstadoEspacio {
        DISPONIBLE,
        MANTENIMIENTO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idEspacio")
    private Integer idEspacio;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "fotoLugar", nullable = false, length = 255)
    private String fotoLugar = "noImagen.jpg";

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private TipoEspacio tipo;

    @Column(name = "capacidad", nullable = false)
    private Integer capacidad;

    @Column(name = "esAlAireLibre", nullable = false)
    private Boolean esAlAireLibre = false;

    @Column(name = "ubicacionFisica", length = 200)
    private String ubicacionFisica;

    @Column(name = "ciudad", nullable = false, length = 100)
    private String ciudad = "Chilpancingo, Guerrero";

    @Column(name = "latitud", precision = 9, scale = 6)
    private BigDecimal latitud;

    @Column(name = "longitud", precision = 9, scale = 6)
    private BigDecimal longitud;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoEspacio estado = EstadoEspacio.DISPONIBLE;

    // estatus lógico independiente del estado de disponibilidad del espacio
    @Column(name = "estatus", nullable = false)
    private Integer estatus = 1;

    @PrePersist
    public void antesDeGuardar() {
        if (fotoLugar == null || fotoLugar.isBlank()) fotoLugar = "noImagen.jpg";
        if (esAlAireLibre == null) esAlAireLibre = false;
        if (estado == null) estado = EstadoEspacio.DISPONIBLE;
        if (ciudad == null || ciudad.isBlank()) ciudad = "Chilpancingo, Guerrero";
        if (estatus == null) estatus = 1;
    }

	public Integer getIdEspacio() {
		return idEspacio;
	}

	public void setIdEspacio(Integer idEspacio) {
		this.idEspacio = idEspacio;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getFotoLugar() {
		return fotoLugar;
	}

	public void setFotoLugar(String fotoLugar) {
		this.fotoLugar = fotoLugar;
	}

	public TipoEspacio getTipo() {
		return tipo;
	}

	public void setTipo(TipoEspacio tipo) {
		this.tipo = tipo;
	}

	public Integer getCapacidad() {
		return capacidad;
	}

	public void setCapacidad(Integer capacidad) {
		this.capacidad = capacidad;
	}

	public Boolean getEsAlAireLibre() {
		return esAlAireLibre;
	}

	public void setEsAlAireLibre(Boolean esAlAireLibre) {
		this.esAlAireLibre = esAlAireLibre;
	}

	public String getUbicacionFisica() {
		return ubicacionFisica;
	}

	public void setUbicacionFisica(String ubicacionFisica) {
		this.ubicacionFisica = ubicacionFisica;
	}

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public BigDecimal getLatitud() { return latitud; }
    public void setLatitud(BigDecimal latitud) { this.latitud = latitud; }
    public BigDecimal getLongitud() { return longitud; }
    public void setLongitud(BigDecimal longitud) { this.longitud = longitud; }

	public EstadoEspacio getEstado() {
		return estado;
	}

	public void setEstado(EstadoEspacio estado) {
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
		return "Espacio [idEspacio=" + idEspacio + ", nombre=" + nombre + ", fotoLugar=" + fotoLugar + ", tipo=" + tipo
				+ ", capacidad=" + capacidad + ", esAlAireLibre=" + esAlAireLibre + ", ubicacionFisica="
				+ ubicacionFisica + ", ciudad=" + ciudad + ", latitud=" + latitud + ", longitud=" + longitud + ", estado=" + estado + ", estatus=" + estatus + "]";
	}

    
}
