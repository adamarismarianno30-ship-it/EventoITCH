package tspw.aasm.service.jpa;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tspw.aasm.Repository.AsistenciaRepository;
import tspw.aasm.Repository.ConstanciaRepository;
import tspw.aasm.Repository.EventoRepository;
import tspw.aasm.Repository.InscripcionRepository;
import tspw.aasm.model.Asistencia;
import tspw.aasm.model.Constancia;
import tspw.aasm.model.Evento;
import tspw.aasm.model.Inscripcion;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.ConstanciaPdfService;
import tspw.aasm.service.IConstanciaService;
import tspw.aasm.service.INotificacionService;

@Service
@Primary
@Transactional
public class ConstanciaServiceJpa implements IConstanciaService {

    @Autowired private ConstanciaRepository repoConstancia;
    @Autowired private EventoRepository repoEvento;
    @Autowired private InscripcionRepository repoInscripcion;
    @Autowired private AsistenciaRepository repoAsistencia;
    @Autowired private ConstanciaPdfService pdfService;
    @Autowired private INotificacionService notificacionService;

    @Value("${file.upload-dir}")
    private String uploadDirString;

    @Override
    public List<Constancia> generarPorEvento(int idEvento) {
        Evento evento = repoEvento.findById(idEvento).orElse(null);
        if (evento == null) throw new IllegalArgumentException("No se encontró el evento.");
        List<Inscripcion> inscripciones = repoInscripcion.findAll().stream()
                .filter(i -> i.getEvento() != null && i.getEvento().getIdEvento().equals(idEvento))
                .filter(i -> i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO)
                .filter(i -> i.getUsuario() != null
                        && (i.getUsuario().getTipoUsuario() == Usuario.TipoUsuario.ESTUDIANTE
                            || i.getUsuario().getTipoUsuario() == Usuario.TipoUsuario.DOCENTE
                            || i.getUsuario().getTipoUsuario() == Usuario.TipoUsuario.INVITADO))
                .toList();

        for (Inscripcion inscripcion : inscripciones) {
            boolean yaTiene = repoConstancia.findAll().stream()
                    .anyMatch(c -> c.getInscripcion() != null
                            && c.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion()));
            if (yaTiene) continue;

            List<Asistencia> registros = repoAsistencia.findAll().stream()
                    .filter(a -> a.getInscripcion() != null
                            && a.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion()))
                    .toList();
            long diasProgramados = registros.size();
            long diasAsistidos = registros.stream().filter(a -> Boolean.TRUE.equals(a.getAsistio())).count();
            if (diasProgramados == 0) continue;
            double porcentaje = (diasAsistidos * 100.0) / diasProgramados;
            double requerido = evento.getPorcentajeAsistencia() == null ? 80.0 : evento.getPorcentajeAsistencia().doubleValue();
            if (porcentaje < requerido) continue;

            Constancia constancia = new Constancia();
            constancia.setInscripcion(inscripcion);
            constancia.setUsuario(inscripcion.getUsuario());
            constancia.setEvento(evento);
            constancia.setFolioUnico("ITCH-" + LocalDateTime.now(ZoneId.of("America/Mexico_City")).getYear()
                    + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            constancia.setFechaEmision(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
            constancia.setUrlDocumentoPDF("constancias/" + constancia.getFolioUnico() + ".pdf");
            constancia.setPlantillaUsada("constancia_eventoitch_v1");

            try {
                Path directorioBase = Path.of(uploadDirString).toAbsolutePath().normalize();
                Path directorioConstancias = directorioBase.resolve("constancias").normalize();
                Files.createDirectories(directorioConstancias);
                Path archivo = directorioConstancias.resolve(constancia.getFolioUnico() + ".pdf").normalize();
                if (!archivo.startsWith(directorioConstancias))
                    throw new IllegalArgumentException("La ruta de la constancia no es válida.");
                Files.write(archivo, pdfService.generarPdf(constancia, porcentaje));
                repoConstancia.save(constancia);
                notificacionService.registrarSistema(inscripcion.getUsuario(), "Constancia disponible",
                        "Ya puedes consultar y descargar tu constancia del evento '" + evento.getTitulo() + "'.");
            } catch (IOException | com.lowagie.text.DocumentException e) {
                throw new IllegalStateException("No fue posible generar la constancia PDF.", e);
            }
        }
        return repoConstancia.findAll().stream()
                .filter(c -> c.getEvento() != null && c.getEvento().getIdEvento().equals(idEvento))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Constancia> buscarPorUsuario(int idUsuario) {
        return repoConstancia.findAll().stream()
                .filter(c -> c.getUsuario() != null && c.getUsuario().getIdUsuario().equals(idUsuario))
                .toList();
    }
}
