package tspw.aasm.model;

import java.math.BigDecimal;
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
@Table(name = "clima")
public class Clima {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idClima")
    private Integer idClima;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idEvento", nullable = false)
    private Evento evento;

    @Column(name = "ciudad", nullable = false, length = 100)
    private String ciudad;

    @Column(name = "latitud", nullable = false, precision = 9, scale = 6)
    private BigDecimal latitud;

    @Column(name = "longitud", nullable = false, precision = 9, scale = 6)
    private BigDecimal longitud;

    @Column(name = "temperatura", precision = 6, scale = 2)
    private BigDecimal temperatura;

    @Column(name = "probabilidadLluvia", precision = 5, scale = 2)
    private BigDecimal probabilidadLluvia;

    @Column(name = "condicionClimatica", length = 120)
    private String condicionClimatica;

    @Column(name = "velocidadViento", precision = 7, scale = 2)
    private BigDecimal velocidadViento;

    @Column(name = "fechaConsulta", nullable = false)
    private LocalDateTime fechaConsulta;

    @Column(name = "fechaPronostico", nullable = false)
    private LocalDateTime fechaPronostico;

    @Column(name = "alertaRiesgo", nullable = false)
    private Boolean alertaRiesgo = false;

    @PrePersist
    public void antesDeGuardar() {
        if (fechaConsulta == null) fechaConsulta = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        if (alertaRiesgo == null) alertaRiesgo = false;
    }

    public Integer getIdClima() { return idClima; }
    public void setIdClima(Integer idClima) { this.idClima = idClima; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public BigDecimal getLatitud() { return latitud; }
    public void setLatitud(BigDecimal latitud) { this.latitud = latitud; }
    public BigDecimal getLongitud() { return longitud; }
    public void setLongitud(BigDecimal longitud) { this.longitud = longitud; }
    public BigDecimal getTemperatura() { return temperatura; }
    public void setTemperatura(BigDecimal temperatura) { this.temperatura = temperatura; }
    public BigDecimal getProbabilidadLluvia() { return probabilidadLluvia; }
    public void setProbabilidadLluvia(BigDecimal probabilidadLluvia) { this.probabilidadLluvia = probabilidadLluvia; }
    public String getCondicionClimatica() { return condicionClimatica; }
    public void setCondicionClimatica(String condicionClimatica) { this.condicionClimatica = condicionClimatica; }
    public BigDecimal getVelocidadViento() { return velocidadViento; }
    public void setVelocidadViento(BigDecimal velocidadViento) { this.velocidadViento = velocidadViento; }
    public LocalDateTime getFechaConsulta() { return fechaConsulta; }
    public void setFechaConsulta(LocalDateTime fechaConsulta) { this.fechaConsulta = fechaConsulta; }
    public LocalDateTime getFechaPronostico() { return fechaPronostico; }
    public void setFechaPronostico(LocalDateTime fechaPronostico) { this.fechaPronostico = fechaPronostico; }
    public Boolean getAlertaRiesgo() { return alertaRiesgo; }
    public void setAlertaRiesgo(Boolean alertaRiesgo) { this.alertaRiesgo = alertaRiesgo; }
}
