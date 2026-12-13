package tspw.aasm.model;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "reporte_generado")
public class ReporteGenerado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idReporte")
    private Integer idReporte;

    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    @Column(name = "tipoReporte", nullable = false, length = 60)
    private String tipoReporte;

    @Column(name = "parametrosFiltro", columnDefinition = "TEXT")
    private String parametrosFiltro;

    @Column(name = "fechaGeneracion", nullable = false)
    private LocalDateTime fechaGeneracion;

    @Column(name = "datosResumen", columnDefinition = "TEXT")
    private String datosResumen;

    @Column(name = "urlDocumentoPDF", length = 500)
    private String urlDocumentoPDF;

    public Integer getIdReporte() { return idReporte; }
    public void setIdReporte(Integer idReporte) { this.idReporte = idReporte; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getTipoReporte() { return tipoReporte; }
    public void setTipoReporte(String tipoReporte) { this.tipoReporte = tipoReporte; }
    public String getParametrosFiltro() { return parametrosFiltro; }
    public void setParametrosFiltro(String parametrosFiltro) { this.parametrosFiltro = parametrosFiltro; }
    public LocalDateTime getFechaGeneracion() { return fechaGeneracion; }
    public void setFechaGeneracion(LocalDateTime fechaGeneracion) { this.fechaGeneracion = fechaGeneracion; }
    public String getDatosResumen() { return datosResumen; }
    public void setDatosResumen(String datosResumen) { this.datosResumen = datosResumen; }
    public String getUrlDocumentoPDF() { return urlDocumentoPDF; }
    public void setUrlDocumentoPDF(String urlDocumentoPDF) { this.urlDocumentoPDF = urlDocumentoPDF; }
}
