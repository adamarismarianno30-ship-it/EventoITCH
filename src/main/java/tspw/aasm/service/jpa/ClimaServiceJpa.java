package tspw.aasm.service.jpa;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tspw.aasm.Repository.ClimaRepository;
import tspw.aasm.Repository.AgendaRepository;
import tspw.aasm.Repository.EventoRepository;
import tspw.aasm.model.Clima;
import tspw.aasm.model.Agenda;
import tspw.aasm.model.Espacio;
import tspw.aasm.model.Evento;
import tspw.aasm.service.IClimaService;
import tspw.aasm.service.INotificacionService;
import tspw.aasm.Repository.InscripcionRepository;

@Service
@Primary
@Transactional
public class ClimaServiceJpa implements IClimaService {

    @Autowired private ClimaRepository repoClima;
    @Autowired private EventoRepository repoEvento;
    @Autowired private AgendaRepository repoAgenda;
    @Autowired private InscripcionRepository repoInscripcion;
    @Autowired private INotificacionService notificacionService;
    @Autowired private JsonMapper objectMapper;

    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    @Override
    public Clima consultarPronostico(int idEvento, LocalDate fecha) {
        Evento evento = repoEvento.findById(idEvento).orElse(null);
        if (evento == null)
            throw new IllegalArgumentException("No se encontró el evento.");
        if (fecha == null) throw new IllegalArgumentException("Selecciona la fecha del evento.");

        Agenda agendaFecha = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()) && a.getEvento() != null
                        && a.getEvento().getIdEvento().equals(idEvento)
                        && !fecha.isBefore(a.getFechaInicio()) && !fecha.isAfter(a.getFechaFin()))
                .findFirst().orElse(null);
        Espacio espacio = agendaFecha != null ? agendaFecha.getEspacio() : evento.getEspacio();
        if (espacio == null)
            throw new IllegalArgumentException("No se encontró un espacio para la fecha seleccionada.");
        if (espacio.getLatitud() == null || espacio.getLongitud() == null)
            throw new IllegalArgumentException("Primero registra la latitud y longitud del espacio para consultar el clima.");

        LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
        if (fecha.isBefore(hoy))
            throw new IllegalArgumentException("No se consulta pronóstico para fechas pasadas.");
        if (fecha.isAfter(hoy.plusDays(16)))
            throw new IllegalArgumentException("El pronóstico todavía no está disponible para esa fecha. Open-Meteo permite consultar hasta 16 días hacia adelante.");

        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + espacio.getLatitud()
                + "&longitude=" + espacio.getLongitud()
                + "&daily=temperature_2m_max,precipitation_probability_max,weather_code,wind_speed_10m_max"
                + "&timezone=America%2FMexico_City&start_date=" + fecha + "&end_date=" + fecha;

        try {
            HttpRequest solicitud = HttpRequest.newBuilder().uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20)).GET().build();
            HttpResponse<String> respuesta = cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() < 200 || respuesta.statusCode() >= 300)
                throw new IllegalArgumentException("El servicio meteorológico no respondió correctamente.");

            JsonNode raiz = objectMapper.readTree(respuesta.body());
            if (raiz.path("error").asBoolean(false))
                throw new IllegalArgumentException(raiz.path("reason").asText("No hay pronóstico para esa fecha."));
            JsonNode diario = raiz.path("daily");
            if (diario.path("time").isMissingNode() || diario.path("time").isEmpty())
                throw new IllegalArgumentException("No se encontró pronóstico para la fecha seleccionada.");

            BigDecimal temperatura = decimal(diario.path("temperature_2m_max").path(0));
            BigDecimal lluvia = decimal(diario.path("precipitation_probability_max").path(0));
            BigDecimal viento = decimal(diario.path("wind_speed_10m_max").path(0));
            int codigoClima = diario.path("weather_code").path(0).asInt(-1);
            boolean riesgo = Boolean.TRUE.equals(evento.getEsAlAireLibre())
                    && ((lluvia != null && lluvia.compareTo(new BigDecimal("60")) >= 0)
                        || (viento != null && viento.compareTo(new BigDecimal("40")) >= 0)
                        || codigoClima >= 95);

            Clima clima = new Clima();
            clima.setEvento(evento);
            clima.setCiudad(espacio.getCiudad());
            clima.setLatitud(espacio.getLatitud());
            clima.setLongitud(espacio.getLongitud());
            clima.setTemperatura(temperatura);
            clima.setProbabilidadLluvia(lluvia);
            clima.setVelocidadViento(viento);
            clima.setCondicionClimatica(describirClima(codigoClima));
            clima.setFechaConsulta(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
            clima.setFechaPronostico(fecha.atTime(12, 0));
            clima.setAlertaRiesgo(riesgo);
            repoClima.save(clima);

            if (riesgo && evento.getEstado() != Evento.EstadoEvento.EN_RIESGO
                    && evento.getEstado() != Evento.EstadoEvento.CANCELADO
                    && evento.getEstado() != Evento.EstadoEvento.FINALIZADO) {
                evento.setEstado(Evento.EstadoEvento.EN_RIESGO);
                repoEvento.save(evento);
                repoInscripcion.findAll().stream()
                        .filter(i -> i.getEvento() != null && i.getEvento().getIdEvento().equals(idEvento))
                        .filter(i -> i.getEstado() == tspw.aasm.model.Inscripcion.EstadoInscripcion.INSCRITO
                                || i.getEstado() == tspw.aasm.model.Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA)
                        .forEach(i -> notificacionService.registrarSistema(i.getUsuario(), "Evento en riesgo por clima",
                                "El pronóstico del evento '" + evento.getTitulo()
                                        + "' indica condiciones meteorológicas desfavorables. El organizador informará cualquier decisión."));
            }
            return clima;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("La consulta del clima fue interrumpida.", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No fue posible consultar el servicio meteorológico.", e);
        }
    }

    private BigDecimal decimal(JsonNode nodo) {
        return nodo == null || nodo.isMissingNode() || nodo.isNull() ? null : BigDecimal.valueOf(nodo.asDouble());
    }

    private String describirClima(int codigo) {
        if (codigo == 0) return "Despejado";
        if (codigo >= 1 && codigo <= 3) return "Parcialmente nublado";
        if (codigo >= 45 && codigo <= 48) return "Niebla";
        if (codigo >= 51 && codigo <= 57) return "Llovizna";
        if (codigo >= 61 && codigo <= 67) return "Lluvia";
        if (codigo >= 71 && codigo <= 77) return "Nieve";
        if (codigo >= 80 && codigo <= 82) return "Chubascos";
        if (codigo >= 85 && codigo <= 86) return "Chubascos de nieve";
        if (codigo >= 95) return "Tormenta eléctrica";
        return "Condición meteorológica variable";
    }
}
