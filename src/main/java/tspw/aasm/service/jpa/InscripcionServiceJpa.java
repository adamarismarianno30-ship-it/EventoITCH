package tspw.aasm.service.jpa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tspw.aasm.Repository.AgendaRepository;
import tspw.aasm.Repository.AsistenciaRepository;
import tspw.aasm.Repository.EventoRepository;
import tspw.aasm.Repository.InscripcionRepository;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.Agenda;
import tspw.aasm.model.Asistencia;
import tspw.aasm.model.Evento;
import tspw.aasm.model.Inscripcion;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.IAsistenciaService;
import tspw.aasm.service.ICodigoQRService;
import tspw.aasm.service.IInscripcionService;
import tspw.aasm.service.INotificacionService;

@Service
@Primary
@Transactional
public class InscripcionServiceJpa implements IInscripcionService {
    @Autowired private InscripcionRepository repoInscripcion;
    @Autowired private EventoRepository repoEvento;
    @Autowired private UsuarioRepository repoUsuario;
    @Autowired private AgendaRepository repoAgenda;
    @Autowired private AsistenciaRepository repoAsistencia;
    @Autowired private IAsistenciaService asistenciaService;
    @Autowired private ICodigoQRService codigoQRService;
    @Autowired private INotificacionService notificacionService;

    @Override
    @Transactional(readOnly = true)
    public List<Inscripcion> buscarTodasInscripciones() {
        List<Inscripcion> lista = repoInscripcion.findAll();
        List<Agenda> agendas = repoAgenda.findAll();
        List<Asistencia> asistencias = repoAsistencia.findAll();

        for (Inscripcion inscripcion : lista) {
            if (inscripcion.getEvento() == null) continue;
            Integer idEvento = inscripcion.getEvento().getIdEvento();
            Set<LocalDate> fechasProgramadas = new HashSet<>();
            for (Agenda agenda : agendas) {
                if (Integer.valueOf(1).equals(agenda.getEstatus())
                        && agenda.getEvento() != null
                        && agenda.getEvento().getIdEvento().equals(idEvento)
                        && agenda.getFechaInicio() != null && agenda.getFechaFin() != null) {
                    for (LocalDate fecha = agenda.getFechaInicio();
                            !fecha.isAfter(agenda.getFechaFin()); fecha = fecha.plusDays(1)) {
                        fechasProgramadas.add(fecha);
                    }
                }
            }
            long dias = fechasProgramadas.size();
            long asistidos = asistencias.stream()
                    .filter(a -> a.getInscripcion() != null
                            && a.getInscripcion().getIdInscripcion().equals(inscripcion.getIdInscripcion()))
                    .filter(a -> Boolean.TRUE.equals(a.getAsistio())).count();
            inscripcion.setDiasProgramados((int) dias);
            inscripcion.setDiasAsistidos((int) asistidos);
        }

        return lista.stream()
                .sorted(Comparator.comparing(Inscripcion::getFechaInscripcion, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Inscripcion> buscarInscripciones(String texto) {
        String filtro = texto == null ? "" : texto.trim().toLowerCase();
        return buscarTodasInscripciones().stream()
                .filter(i -> filtro.isEmpty()
                        || String.valueOf(i.getIdInscripcion()).contains(filtro)
                        || (i.getEvento() != null && i.getEvento().getTitulo().toLowerCase().contains(filtro))
                        || (i.getUsuario() != null && (
                                (i.getUsuario().getNombre() != null && i.getUsuario().getNombre().toLowerCase().contains(filtro))
                                || (i.getUsuario().getApellidos() != null && i.getUsuario().getApellidos().toLowerCase().contains(filtro))
                                || (i.getUsuario().getNumeroControlRFC() != null && i.getUsuario().getNumeroControlRFC().toLowerCase().contains(filtro)))))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Inscripcion> buscarInscripcionesPorUsuario(int idUsuario) {
        return buscarTodasInscripciones().stream()
                .filter(i -> i.getUsuario() != null
                        && i.getUsuario().getIdUsuario().equals(idUsuario))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Inscripcion buscarInscripcionPorId(int idInscripcion) {
        Optional<Inscripcion> optional = repoInscripcion.findById(idInscripcion);
        if (optional.isPresent()) return optional.get();
        return null;
    }
    @Override
    @Transactional(readOnly = true)
    public List<Evento> buscarEventosDisponibles() {

        LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Mexico_City"));

        List<Agenda> agendas = repoAgenda.findAll();

        return repoEvento.findAll().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))
                .filter(e -> e.getEstado() != Evento.EstadoEvento.CANCELADO
                        && e.getEstado() != Evento.EstadoEvento.FINALIZADO)
                .filter(e -> agendas.stream().anyMatch(a ->
                        Integer.valueOf(1).equals(a.getEstatus())
                        && a.getEvento() != null
                        && a.getEvento().getIdEvento().equals(e.getIdEvento())
                        && a.getEstadoDisponibilidad() == Agenda.Disponibilidad.DISPONIBLE
                        && a.getFechaFin() != null
                        && a.getHoraFin() != null
                        && LocalDateTime.of(a.getFechaFin(), a.getHoraFin()).isAfter(ahora)))
                .sorted(Comparator.comparing(Evento::getTitulo))
                .collect(Collectors.toList());
    }
@Override
public synchronized Inscripcion solicitarInscripcion(int idEvento, int idUsuario) {

    Evento evento = repoEvento.findById(idEvento).orElse(null);
    Usuario usuario = repoUsuario.findById(idUsuario).orElse(null);

    if (evento == null || !Integer.valueOf(1).equals(evento.getEstatus())) {
        throw new IllegalArgumentException("Selecciona un evento activo.");
    }

    if (usuario == null || !Integer.valueOf(1).equals(usuario.getEstado())
            || usuario.getTipoUsuario() != Usuario.TipoUsuario.INVITADO) {
        throw new IllegalArgumentException("Solo un invitado activo puede solicitar inscripción.");
    }

    if (evento.getEstado() == Evento.EstadoEvento.CANCELADO
            || evento.getEstado() == Evento.EstadoEvento.FINALIZADO) {
        throw new IllegalArgumentException("No puedes solicitar inscripción a un evento cancelado o finalizado.");
    }

    boolean yaExiste = repoInscripcion.findAll().stream()
            .anyMatch(i -> i.getEvento() != null
                    && i.getUsuario() != null
                    && i.getEvento().getIdEvento().equals(idEvento)
                    && i.getUsuario().getIdUsuario().equals(idUsuario)
                    && (i.getEstado() == Inscripcion.EstadoInscripcion.PENDIENTE
                        || i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO
                        || i.getEstado() == Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA));

    if (yaExiste) {
        throw new IllegalArgumentException(
                "Ya tienes una solicitud pendiente o una inscripción para este evento.");
    }

    if (!tieneAgendaDisponible(idEvento)) {
        throw new IllegalArgumentException(
                "El evento no tiene agendas disponibles para inscripción.");
    
    }

    Inscripcion solicitud = new Inscripcion();
    solicitud.setEvento(evento);
    solicitud.setUsuario(usuario);
    solicitud.setFechaInscripcion(
            LocalDateTime.now(ZoneId.of("America/Mexico_City")));
    solicitud.setEstado(Inscripcion.EstadoInscripcion.PENDIENTE);

    Inscripcion guardada = repoInscripcion.saveAndFlush(solicitud);

    try {
        notificacionService.registrarSistema(usuario,
                "Solicitud enviada",
                "Tu solicitud para participar en el evento '" + evento.getTitulo()
                        + "' fue enviada y está pendiente de revisión.");
    } catch (Exception e) {
        System.err.println("No se pudo registrar la notificación: " + e.getMessage());
    }

    return guardada;
}

@Override
@Transactional(readOnly = true)
public List<Inscripcion> buscarSolicitudesPendientes() {

    return buscarTodasInscripciones().stream()
            .filter(i -> i.getEstado() == Inscripcion.EstadoInscripcion.PENDIENTE)
            .collect(Collectors.toList());
}

@Override
public synchronized void aprobarSolicitud(int idInscripcion) {

    Inscripcion solicitud = repoInscripcion.findById(idInscripcion).orElse(null);

    if (solicitud == null
            || solicitud.getEstado() != Inscripcion.EstadoInscripcion.PENDIENTE) {
        throw new IllegalArgumentException("No se encontró una solicitud pendiente.");
    }

    Evento evento = solicitud.getEvento();
    Usuario usuario = solicitud.getUsuario();

    if (evento == null || usuario == null) {
        throw new IllegalArgumentException("La solicitud no tiene un evento o usuario válido.");
    }

    if (!Integer.valueOf(1).equals(evento.getEstatus())
            || evento.getEstado() == Evento.EstadoEvento.CANCELADO
            || evento.getEstado() == Evento.EstadoEvento.FINALIZADO) {
        throw new IllegalArgumentException("El evento ya no está disponible.");
    }

    if (evento.getCupoMaximo() == null || evento.getCupoMaximo() < 1) {
        throw new IllegalArgumentException("El evento no tiene un cupo máximo válido.");
    }

    List<Agenda> agendasEvento = repoAgenda.findAll().stream()
            .filter(a -> Integer.valueOf(1).equals(a.getEstatus())
                    && a.getEvento() != null
                    && a.getEvento().getIdEvento().equals(evento.getIdEvento()))
            .toList();

    LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));

    if (agendasEvento.isEmpty()
            || !tieneAgendaDisponible(evento.getIdEvento())) {
        throw new IllegalArgumentException(
                "El evento ya no tiene agendas disponibles.");
    }

    // Comprobar que no exista otra inscripción activa para el mismo evento.
    boolean duplicada = repoInscripcion.findAll().stream()
            .anyMatch(i -> !i.getIdInscripcion().equals(idInscripcion)
                    && i.getEvento() != null
                    && i.getUsuario() != null
                    && i.getEvento().getIdEvento().equals(evento.getIdEvento())
                    && i.getUsuario().getIdUsuario().equals(usuario.getIdUsuario())
                    && (i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO
                        || i.getEstado() == Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA));

    if (duplicada) {
        throw new IllegalArgumentException("El usuario ya tiene una inscripción activa para este evento.");
    }

    // Comprobar traslapes con otras inscripciones confirmadas o en espera.
    List<Agenda> agendasActivas = repoAgenda.findAll().stream()
            .filter(a -> Integer.valueOf(1).equals(a.getEstatus())
                    && a.getEvento() != null)
            .toList();

    for (Inscripcion existente : repoInscripcion.findAll()) {

        if (existente.getIdInscripcion().equals(idInscripcion)
                || existente.getUsuario() == null
                || !existente.getUsuario().getIdUsuario().equals(usuario.getIdUsuario())
                || existente.getEvento() == null
                || (existente.getEstado() != Inscripcion.EstadoInscripcion.INSCRITO
                    && existente.getEstado() != Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA)) {
            continue;
        }

        List<Agenda> agendasAnteriores = agendasActivas.stream()
                .filter(a -> a.getEvento().getIdEvento()
                        .equals(existente.getEvento().getIdEvento()))
                .toList();

        boolean traslape = agendasEvento.stream().anyMatch(nueva ->
                agendasAnteriores.stream().anyMatch(anterior ->
                        !anterior.getFechaFin().isBefore(nueva.getFechaInicio())
                        && !anterior.getFechaInicio().isAfter(nueva.getFechaFin())
                        && anterior.getHoraInicio().isBefore(nueva.getHoraFin())
                        && anterior.getHoraFin().isAfter(nueva.getHoraInicio())));

        if (traslape) {
            throw new IllegalArgumentException(
                    "El usuario ya está inscrito en otro evento que coincide en fecha y horario.");
        }
    }

    if (contarInscritos(evento.getIdEvento()) < evento.getCupoMaximo()) {

        solicitud.setEstado(Inscripcion.EstadoInscripcion.INSCRITO);
        repoInscripcion.save(solicitud);

        asistenciaService.crearRegistrosDeInscripcion(solicitud);
        codigoQRService.generarParaInscripcion(solicitud);

        notificacionService.registrarSistema(usuario,
                "Solicitud aprobada",
                "Tu participación en el evento '" + evento.getTitulo()
                        + "' fue aprobada. Tu inscripción está confirmada.");

    } else {

        solicitud.setEstado(Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA);
        repoInscripcion.save(solicitud);

        notificacionService.registrarSistema(usuario,
                "Solicitud aprobada",
                "Tu solicitud para el evento '" + evento.getTitulo()
                        + "' fue aprobada, pero el cupo está completo. Quedaste en lista de espera.");
    }
}

@Override
public synchronized void rechazarSolicitud(int idInscripcion) {

    Inscripcion solicitud = repoInscripcion.findById(idInscripcion).orElse(null);

    if (solicitud == null
            || solicitud.getEstado() != Inscripcion.EstadoInscripcion.PENDIENTE) {
        throw new IllegalArgumentException("No se encontró una solicitud pendiente.");
    }

    solicitud.setEstado(Inscripcion.EstadoInscripcion.RECHAZADO);
    repoInscripcion.save(solicitud);

    notificacionService.registrarSistema(solicitud.getUsuario(),
            "Solicitud rechazada",
            "Tu solicitud para participar en el evento '"
                    + solicitud.getEvento().getTitulo()
                    + "' no fue aprobada.");
}


    @Override
    public synchronized Inscripcion registrarInscripcion(int idEvento, int idUsuario) {
        Evento evento = repoEvento.findById(idEvento).orElse(null);
        Usuario usuario = repoUsuario.findById(idUsuario).orElse(null);
        if (evento == null || !Integer.valueOf(1).equals(evento.getEstatus()))
            throw new IllegalArgumentException("Selecciona un evento activo.");
        if (usuario == null || !Integer.valueOf(1).equals(usuario.getEstado())
                || usuario.getTipoUsuario() == Usuario.TipoUsuario.ADMINISTRADOR
                || usuario.getTipoUsuario() == Usuario.TipoUsuario.ORGANIZADOR)
            throw new IllegalArgumentException("Selecciona un estudiante, docente o invitado activo.");
        if (evento.getEstado() == Evento.EstadoEvento.CANCELADO || evento.getEstado() == Evento.EstadoEvento.FINALIZADO)
            throw new IllegalArgumentException("No se permiten inscripciones para un evento cancelado o finalizado.");
        if (evento.getCupoMaximo() == null || evento.getCupoMaximo() < 1)
            throw new IllegalArgumentException("El evento no tiene un cupo máximo válido.");

        List<Agenda> agendasEvento = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus())
                        && a.getEvento() != null && a.getEvento().getIdEvento().equals(idEvento))
                .collect(Collectors.toList());
        if (agendasEvento.isEmpty() || !tieneAgendaDisponible(idEvento)) {
            throw new IllegalArgumentException(
                    "El evento no tiene agendas disponibles para inscripción.");
        }

        // Una persona no puede estar inscrita en dos eventos con fechas y horas traslapadas.
        List<Agenda> agendasActivas = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                .filter(a -> a.getEvento() != null)
                .collect(Collectors.toList());
        for (Inscripcion existente : repoInscripcion.findAll()) {
        	if (existente.getUsuario() == null
        	        || !existente.getUsuario().getIdUsuario().equals(idUsuario)
        	        || existente.getEstado() != Inscripcion.EstadoInscripcion.INSCRITO
        	           && existente.getEstado() != Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA
        	        || existente.getEvento() == null) continue;
            List<Agenda> agendasAnteriores = agendasActivas.stream()
                    .filter(a -> a.getEvento().getIdEvento().equals(existente.getEvento().getIdEvento()))
                    .toList();
            boolean horarioOcupado = agendasEvento.stream().anyMatch(nueva -> agendasAnteriores.stream().anyMatch(anterior ->
                    !anterior.getFechaFin().isBefore(nueva.getFechaInicio())
                    && !anterior.getFechaInicio().isAfter(nueva.getFechaFin())
                    && anterior.getHoraInicio().isBefore(nueva.getHoraFin())
                    && anterior.getHoraFin().isAfter(nueva.getHoraInicio())));
            if (horarioOcupado)
                throw new IllegalArgumentException("La persona ya está inscrita en otro evento que coincide en fecha y horario.");
        }

        boolean yaRegistrado = repoInscripcion.findAll().stream()
                .anyMatch(i -> i.getEvento() != null && i.getUsuario() != null
                        && i.getEvento().getIdEvento().equals(idEvento)
                        && i.getUsuario().getIdUsuario().equals(idUsuario)
                        && (i.getEstado() == Inscripcion.EstadoInscripcion.PENDIENTE
                        || i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO
                        || i.getEstado() == Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA));
        if (yaRegistrado) throw new IllegalArgumentException("El estudiante ya tiene una inscripción activa o en lista de espera para este evento.");

        long inscritos = contarInscritos(idEvento);
        Inscripcion inscripcion = new Inscripcion();
        inscripcion.setEvento(evento);
        inscripcion.setUsuario(usuario);
        inscripcion.setFechaInscripcion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
        if (inscritos < evento.getCupoMaximo()) {
            inscripcion.setEstado(Inscripcion.EstadoInscripcion.INSCRITO);
        } else {
            inscripcion.setEstado(Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA);
        }
        Inscripcion guardada = repoInscripcion.save(inscripcion);

        if (guardada.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO) {
            asistenciaService.crearRegistrosDeInscripcion(guardada);
            codigoQRService.generarParaInscripcion(guardada);
            notificacionService.registrarSistema(usuario, "Inscripción confirmada",
                    "Tu inscripción al evento '" + evento.getTitulo() + "' fue confirmada.");
        } else {
            notificacionService.registrarSistema(usuario, "Lista de espera",
                    "El cupo del evento '" + evento.getTitulo() + "' está completo. Conservas tu lugar en la lista de espera.");
        }
        return guardada;
    }

    @Override
    public synchronized void cancelarInscripcion(int idInscripcion) {
        Inscripcion inscripcion = repoInscripcion.findById(idInscripcion).orElse(null);
        if (inscripcion == null) throw new IllegalArgumentException("No se encontró la inscripción.");
        if (inscripcion.getEstado() == Inscripcion.EstadoInscripcion.CANCELADO)
            throw new IllegalArgumentException("La inscripción ya está cancelada.");

        boolean liberaCupo = inscripcion.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO;
        inscripcion.setEstado(Inscripcion.EstadoInscripcion.CANCELADO);
        repoInscripcion.save(inscripcion);
        codigoQRService.invalidarPorInscripcion(inscripcion);
        notificacionService.registrarSistema(inscripcion.getUsuario(), "Inscripción cancelada",
                "Tu inscripción al evento '" + inscripcion.getEvento().getTitulo() + "' fue cancelada.");

        if (liberaCupo) promoverPrimeroEnEspera(inscripcion.getEvento());
    }

    private void promoverPrimeroEnEspera(Evento evento) {
        long inscritos = contarInscritos(evento.getIdEvento());
        while (inscritos < evento.getCupoMaximo()) {
            Inscripcion siguiente = repoInscripcion.findAll().stream()
                    .filter(i -> i.getEvento() != null
                            && i.getEvento().getIdEvento().equals(evento.getIdEvento())
                            && i.getEstado() == Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA)
                    .sorted(Comparator.comparing(Inscripcion::getFechaInscripcion)
                            .thenComparing(Inscripcion::getIdInscripcion))
                    .findFirst().orElse(null);
            if (siguiente == null) break;
            siguiente.setEstado(Inscripcion.EstadoInscripcion.INSCRITO);
            repoInscripcion.save(siguiente);
            asistenciaService.crearRegistrosDeInscripcion(siguiente);
            codigoQRService.generarParaInscripcion(siguiente);
            notificacionService.registrarSistema(siguiente.getUsuario(), "Cupo disponible",
                    "Se liberó un cupo y tu inscripción al evento '" + evento.getTitulo() + "' fue confirmada.");
            inscritos++;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long contarInscritos(int idEvento) {
        return repoInscripcion.findAll().stream()
                .filter(i -> i.getEvento() != null && i.getEvento().getIdEvento().equals(idEvento))
                .filter(i -> i.getEstado() == Inscripcion.EstadoInscripcion.INSCRITO)
                .count();
    }

    @Override
    @Transactional(readOnly = true)
    public long contarEnEspera(int idEvento) {
        return repoInscripcion.findAll().stream()
                .filter(i -> i.getEvento() != null && i.getEvento().getIdEvento().equals(idEvento))
                .filter(i -> i.getEstado() == Inscripcion.EstadoInscripcion.EN_LISTA_ESPERA)
                .count();
    }
    private boolean tieneAgendaDisponible(int idEvento) {

        LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Mexico_City"));

        return repoAgenda.findAll().stream()
                .anyMatch(a -> Integer.valueOf(1).equals(a.getEstatus())
                        && a.getEvento() != null
                        && a.getEvento().getIdEvento().equals(idEvento)
                        && a.getEstadoDisponibilidad() == Agenda.Disponibilidad.DISPONIBLE
                        && a.getFechaFin() != null
                        && a.getHoraFin() != null
                        && LocalDateTime.of(a.getFechaFin(), a.getHoraFin()).isAfter(ahora));
    }
}
