package tspw.aasm.model;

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

@Entity
@Table(name = "codigo_qr_evento")
public class CodigoQREvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCodigoQREvento")
    private Integer idCodigoQREvento;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idEvento", nullable = false, unique = true)
    private Evento evento;

    @Column(name = "codigoHash", nullable = false, length = 64, unique = true)
    private String codigoHash;

    @Column(name = "codigoToken", nullable = false, length = 80)
    private String codigoToken;

    @Column(name = "versionQR", nullable = false)
    private Integer versionQR = 1;

    @Column(name = "qrImagenBase64_URL", nullable = false, columnDefinition = "LONGTEXT")
    private String qrImagenBase64Url;

    @Column(name = "fechaGeneracion", nullable = false)
    private LocalDateTime fechaGeneracion;

    @PrePersist
    public void antesDeGuardar() {
        if (fechaGeneracion == null) {
            fechaGeneracion = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        }
        if (versionQR == null) versionQR = 1;
    }

    public Integer getIdCodigoQREvento() { return idCodigoQREvento; }
    public void setIdCodigoQREvento(Integer idCodigoQREvento) { this.idCodigoQREvento = idCodigoQREvento; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public String getCodigoHash() { return codigoHash; }
    public void setCodigoHash(String codigoHash) { this.codigoHash = codigoHash; }
    public String getCodigoToken() { return codigoToken; }
    public void setCodigoToken(String codigoToken) { this.codigoToken = codigoToken; }
    public Integer getVersionQR() { return versionQR; }
    public void setVersionQR(Integer versionQR) { this.versionQR = versionQR; }
    public String getQrImagenBase64Url() { return qrImagenBase64Url; }
    public void setQrImagenBase64Url(String qrImagenBase64Url) { this.qrImagenBase64Url = qrImagenBase64Url; }
    public LocalDateTime getFechaGeneracion() { return fechaGeneracion; }
    public void setFechaGeneracion(LocalDateTime fechaGeneracion) { this.fechaGeneracion = fechaGeneracion; }
}
