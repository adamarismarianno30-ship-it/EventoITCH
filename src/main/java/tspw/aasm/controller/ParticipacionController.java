package tspw.aasm.controller;

import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tspw.aasm.Repository.SolicitudParticipacionRepository;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.Evento;
import tspw.aasm.model.SolicitudParticipacion;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.IEventoService;
import tspw.aasm.service.IInscripcionService;
import tspw.aasm.service.INotificacionService;
import tspw.aasm.service.IUsuarioService;

@Controller
@RequestMapping("/participacion")
public class ParticipacionController {

    @Autowired private SolicitudParticipacionRepository repoSolicitud;
    @Autowired private UsuarioRepository repoUsuario;
    @Autowired private IEventoService eventoService;
    @Autowired private IUsuarioService usuarioService;
    @Autowired private IInscripcionService inscripcionService;
    @Autowired private INotificacionService notificacionService;

    @GetMapping("/mis-solicitudes")
    public String misSolicitudes(Authentication authentication, Model model) {
        Usuario docente = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        model.addAttribute("listaSolicitud", repoSolicitud.findAll().stream()
                .filter(s -> s.getDocente() != null && docente != null
                        && s.getDocente().getIdUsuario().equals(docente.getIdUsuario()))
                .sorted((a, b) -> b.getFechaSolicitud().compareTo(a.getFechaSolicitud())).toList());
        return "participacion/misSolicitudes";
    }

    @PostMapping("/solicitar")
    public String solicitar(@RequestParam("idEvento") int idEvento,
            Authentication authentication, RedirectAttributes attributes) {
        Usuario docente = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        try {
            if (docente == null || (docente.getTipoUsuario() != Usuario.TipoUsuario.DOCENTE
                    && docente.getTipoUsuario() != Usuario.TipoUsuario.INVITADO))
                throw new IllegalArgumentException("Esta opción está disponible para docentes e invitados.");
            Evento evento = eventoService.buscarEventoPorId(idEvento);
            if (evento == null || !Integer.valueOf(1).equals(evento.getEstatus())
                    || evento.getEstado() == Evento.EstadoEvento.CANCELADO
                    || evento.getEstado() == Evento.EstadoEvento.FINALIZADO)
                throw new IllegalArgumentException("El evento no está disponible para solicitar participación.");

            SolicitudParticipacion solicitud = repoSolicitud.findAll().stream()
                    .filter(s -> s.getEvento() != null && s.getDocente() != null
                            && s.getEvento().getIdEvento().equals(idEvento)
                            && s.getDocente().getIdUsuario().equals(docente.getIdUsuario()))
                    .findFirst().orElse(new SolicitudParticipacion());
            if (solicitud.getEstado() == SolicitudParticipacion.EstadoSolicitud.PENDIENTE
                    || solicitud.getEstado() == SolicitudParticipacion.EstadoSolicitud.APROBADA)
                throw new IllegalArgumentException("Ya existe una solicitud pendiente o aprobada para este evento.");

            solicitud.setEvento(evento);
            solicitud.setDocente(docente);
            solicitud.setEstado(SolicitudParticipacion.EstadoSolicitud.PENDIENTE);
            solicitud.setFechaSolicitud(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
            solicitud.setFechaRespuesta(null);
            solicitud.setUsuarioRevisor(null);
            solicitud.setObservaciones(null);
            repoSolicitud.save(solicitud);

            repoUsuario.findAll().stream()
                    .filter(u -> Integer.valueOf(1).equals(u.getEstado()))
                    .filter(u -> u.getTipoUsuario() == Usuario.TipoUsuario.ORGANIZADOR
                            || u.getTipoUsuario() == Usuario.TipoUsuario.ADMINISTRADOR)
                    .forEach(u -> notificacionService.registrarSistema(u, "Solicitud de participación",
                            docente.getNombre() + " " + docente.getApellidos()
                                    + " solicita participar en el evento '" + evento.getTitulo() + "'."));
            notificacionService.registrarSistema(docente, "Solicitud enviada",
                    "Tu solicitud para participar en '" + evento.getTitulo() + "' fue enviada al organizador.");
            attributes.addFlashAttribute("msg", "Tu solicitud de participación fue enviada.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/participacion/mis-solicitudes";
    }

    @GetMapping("/lista")
    public String listarSolicitudes(Model model) {
        model.addAttribute("listaSolicitud", repoSolicitud.findAll().stream()
                .sorted((a, b) -> b.getFechaSolicitud().compareTo(a.getFechaSolicitud())).toList());
        return "participacion/listaSolicitudes";
    }

    @PostMapping("/resolver")
    public String resolver(@RequestParam("id") int idSolicitud,
            @RequestParam("estado") SolicitudParticipacion.EstadoSolicitud estado,
            @RequestParam(name = "observaciones", required = false) String observaciones,
            Authentication authentication, RedirectAttributes attributes) {
        try {
            if (estado == SolicitudParticipacion.EstadoSolicitud.PENDIENTE)
                throw new IllegalArgumentException("Selecciona aprobar o rechazar la solicitud.");
            SolicitudParticipacion solicitud = repoSolicitud.findById(idSolicitud).orElse(null);
            if (solicitud == null) throw new IllegalArgumentException("No se encontró la solicitud.");
            if (solicitud.getEstado() != SolicitudParticipacion.EstadoSolicitud.PENDIENTE)
                throw new IllegalArgumentException("La solicitud ya fue atendida.");

            Usuario revisor = usuarioService.buscarUsuarioPorUsername(authentication.getName());
            solicitud.setEstado(estado);
            solicitud.setFechaRespuesta(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
            solicitud.setUsuarioRevisor(revisor);
            solicitud.setObservaciones(observaciones);
            repoSolicitud.save(solicitud);

            String resultado;
            if (estado == SolicitudParticipacion.EstadoSolicitud.APROBADA) {
                var inscripcion = inscripcionService.registrarInscripcion(
                        solicitud.getEvento().getIdEvento(), solicitud.getDocente().getIdUsuario());
                resultado = inscripcion.getEstado() == tspw.aasm.model.Inscripcion.EstadoInscripcion.INSCRITO
                        ? "Tu participación fue aprobada. Ya estás inscrito y se generaron tus asistencias y códigos QR."
                        : "Tu participación fue aprobada, pero el cupo está lleno y quedaste en lista de espera.";
            } else {
                resultado = "Tu solicitud para participar en '" + solicitud.getEvento().getTitulo() + "' fue rechazada.";
            }
            if (observaciones != null && !observaciones.isBlank()) resultado += " Observaciones: " + observaciones;
            notificacionService.registrarSistema(solicitud.getDocente(), "Respuesta a solicitud de participación", resultado);
            if (revisor != null) notificacionService.registrarSistema(revisor, "Solicitud atendida",
                    "Se registró la respuesta a la solicitud de " + solicitud.getDocente().getNombre() + " "
                            + solicitud.getDocente().getApellidos() + " para '" + solicitud.getEvento().getTitulo() + "'.");
            attributes.addFlashAttribute("msg", "La solicitud fue atendida y se notificó a ambas partes.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/participacion/lista";
    }
}
