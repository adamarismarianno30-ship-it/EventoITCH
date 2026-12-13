package tspw.aasm.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "codigo_qr")
public class CodigoQR {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCodigoQR")
    private Integer idCodigoQR;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idInscripcion", nullable = false)
    private Inscripcion inscripcion;

    @Column(name = "codigoHash", nullable = false, length = 64, unique = true)
    private String codigoHash;

    // Token recuperable para volver a dibujar el QR con la IP/dominio actual.
    @Column(name = "codigoToken", length = 80)
    private String codigoToken;

    @Column(name = "versionQR", nullable = false)
    private Integer versionQR = 1;

    @Column(name = "qrImagenBase64_URL", nullable = false, columnDefinition = "LONGTEXT")
    private String qrImagenBase64Url;

    @Column(name = "fechaGeneracion", nullable = false)
    private LocalDateTime fechaGeneracion;

    @Column(name = "fechaExpiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    @Column(name = "fechaEvento", nullable = false)
    private LocalDate fechaEvento;

    @Column(name = "fueUsado", nullable = false)
    private Boolean fueUsado = false;

    @PrePersist
    public void antesDeGuardar() {
        if (fechaGeneracion == null) fechaGeneracion = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        if (fueUsado == null) fueUsado = false;
    }

    

    public Integer getIdCodigoQR() {
		return idCodigoQR;
	}



	public void setIdCodigoQR(Integer idCodigoQR) {
		this.idCodigoQR = idCodigoQR;
	}



	public Inscripcion getInscripcion() {
		return inscripcion;
	}



	public void setInscripcion(Inscripcion inscripcion) {
		this.inscripcion = inscripcion;
	}



	public String getCodigoHash() {
		return codigoHash;
	}



	public void setCodigoHash(String codigoHash) {
		this.codigoHash = codigoHash;
	}



    public String getCodigoToken() { return codigoToken; }
    public void setCodigoToken(String codigoToken) { this.codigoToken = codigoToken; }
    public Integer getVersionQR() { return versionQR; }
    public void setVersionQR(Integer versionQR) { this.versionQR = versionQR; }

	public String getQrImagenBase64Url() {
		return qrImagenBase64Url;
	}



	public void setQrImagenBase64Url(String qrImagenBase64Url) {
		this.qrImagenBase64Url = qrImagenBase64Url;
	}



	public LocalDateTime getFechaGeneracion() {
		return fechaGeneracion;
	}



	public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
		this.fechaGeneracion = fechaGeneracion;
	}



	public LocalDateTime getFechaExpiracion() {
		return fechaExpiracion;
	}



	public void setFechaExpiracion(LocalDateTime fechaExpiracion) {
		this.fechaExpiracion = fechaExpiracion;
	}



	public LocalDate getFechaEvento() {
		return fechaEvento;
	}



	public void setFechaEvento(LocalDate fechaEvento) {
		this.fechaEvento = fechaEvento;
	}



	public Boolean getFueUsado() {
		return fueUsado;
	}



	public void setFueUsado(Boolean fueUsado) {
		this.fueUsado = fueUsado;
	}



	@Override
	public String toString() {
		return "CodigoQR [idCodigoQR=" + idCodigoQR + ", inscripcion=" + inscripcion + ", codigoHash=" + codigoHash
				+ ", qrImagenBase64Url=" + qrImagenBase64Url + ", fechaGeneracion=" + fechaGeneracion
				+ ", fechaExpiracion=" + fechaExpiracion + ", fechaEvento=" + fechaEvento + ", fueUsado=" + fueUsado
				+ "]";
	}



	@Transient
    public boolean isVigente() {
        return !Boolean.TRUE.equals(fueUsado) && fechaExpiracion != null
                && fechaExpiracion.isAfter(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
    }
}
