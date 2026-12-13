package tspw.aasm.service.jpa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tspw.aasm.Repository.AgendaRepository;
import tspw.aasm.Repository.AsistenciaRepository;
import tspw.aasm.Repository.CodigoQRRepository;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.Agenda;
import tspw.aasm.model.Asistencia;
import tspw.aasm.model.Inscripcion;
import tspw.aasm.service.IAsistenciaService;
import org.springframework.security.access.AccessDeniedException;
import tspw.aasm.model.Usuario;

@Service
@Primary
@Transactional
public class AsistenciaServiceJpa implements IAsistenciaService {
    @Autowired private AsistenciaRepository repoAsistencia;
    @Autowired private AgendaRepository repoAgenda;
    @Autowired private CodigoQRRepository repoCodigoQR;
    @Autowired private UsuarioRepository repoUsuario;

    @Override
    @Transactional(readOnly = true)
    public List<Asistencia> buscarTodasAsistencias() {
        return repoAsistencia.findAll().stream()
                .filter(a -> a.getInscripcion() != null && a.getInscripcion().getEstado() == Inscripcion.EstadoInscripcion.INSCRITO)
                .sorted(Comparator.comparing(Asistencia::getFechaEvento, Comparator.nullsLast(Comparator.<LocalDate>naturalOrder()))
                        .thenComparing(a -> a.getEvento() == null ? "" : a.getEvento().getTitulo())
                        .thenComparing(a -> a.getUsuario() == null ? "" : a.getUsuario().getNombre()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Asistencia> buscarAsistenciasPorUsuario(int idUsuario) {
        return buscarTodasAsistencias().stream()
                .filter(a -> a.getUsuario() != null && a.getUsuario().getIdUsuario().equals(idUsuario))
                .collect(Collectors.toList());
    }

    @Override
    public void crearRegistrosDeInscripcion(Inscripcion inscripcion) {
        List<Agenda> agendas = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                .filter(a -> a.getEvento() != null
                        && a.getEvento().getIdEvento().equals(inscripcion.getEvento().getIdEvento()))
                .filter(a -> a.getFechaInicio() != null && a.getFechaFin() != null)
                .sorted(Comparator.comparing(Agenda::getFechaInicio))
                .collect(Collectors.toList());

        if (agendas.isEmpty()) {
            throw new IllegalArgumentException("El evento no tiene un periodo activo en la agenda.");
        }

        for (Agenda agenda : agendas) {
            for (LocalDate fecha = agenda.getFechaInicio();
                    !fecha.isAfter(agenda.getFechaFin()); fecha = fecha.plusDays(1)) {
                LocalDate fechaActual = fecha;

                boolean existe = repoAsistencia.findAll().stream()
                        .anyMatch(a -> a.getInscripcion() != null
                                && a.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion())
                                && fechaActual.equals(a.getFechaEvento()));

                if (!existe) {
                    Asistencia asistencia = new Asistencia();
                    asistencia.setInscripcion(inscripcion);
                    asistencia.setEvento(inscripcion.getEvento());
                    asistencia.setUsuario(inscripcion.getUsuario());
                    asistencia.setFechaEvento(fechaActual);
                    asistencia.setAsistio(false);
                    repoAsistencia.save(asistencia);
                }
            }
        }
    }

    @Override
    public void editarAsistencia(int idAsistencia, boolean asistio, String username) {
        Asistencia asistencia = repoAsistencia.findById(idAsistencia).orElse(null);
        if (asistencia == null) throw new IllegalArgumentException("No se encontró el registro de asistencia.");

        asistencia.setAsistio(asistio);
        if (asistio) {
            asistencia.setFechaHoraEntrada(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
            asistencia.setMetodoValidacion(Asistencia.MetodoValidacion.MANUAL);
        } else {
            asistencia.setFechaHoraEntrada(null);
            asistencia.setMetodoValidacion(null);
        }
        asistencia.setUsuarioModifico(repoUsuario.findByUsername(username).orElse(null));
        asistencia.setFechaModificacion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
        repoAsistencia.save(asistencia);

        // Si administración retira una asistencia, deja de marcar el QR como usado.
        if (!asistio) {
            repoCodigoQR.findAll().stream()
                    .filter(q -> q.getInscripcion() != null
                            && q.getInscripcion().getIdInscripcion().equals(asistencia.getInscripcion().getIdInscripcion())
                            && asistencia.getFechaEvento().equals(q.getFechaEvento()))
                    .forEach(q -> {
                        q.setFueUsado(false);
                        repoCodigoQR.save(q);
                    });
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> buscarEstudiantes(String texto) {

        String criterio = texto == null ? "" : texto.trim();

        return repoUsuario.buscarPersonasPorLike(
                criterio,
                List.of(Usuario.TipoUsuario.ESTUDIANTE)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Usuario buscarEstudiantePorId(int idUsuario) {

        Usuario alumno = repoUsuario.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el estudiante."
                ));

        if (alumno.getTipoUsuario() != Usuario.TipoUsuario.ESTUDIANTE
                || !Integer.valueOf(1).equals(alumno.getEstado())) {

            throw new AccessDeniedException(
                    "Solo se pueden consultar las asistencias de estudiantes activos."
            );
        }

        return alumno;
    }
}
