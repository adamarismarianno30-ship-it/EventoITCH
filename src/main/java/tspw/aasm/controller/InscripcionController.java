package tspw.aasm.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tspw.aasm.model.Inscripcion;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.IInscripcionService;
import tspw.aasm.service.IUsuarioService;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.stream.Collectors;

import tspw.aasm.model.Agenda;
import tspw.aasm.service.IAgendaService;

@Controller
@RequestMapping("/inscripciones")
public class InscripcionController {

    @Autowired private IInscripcionService inscripcionService;
    @Autowired private IUsuarioService usuarioService;
    @Autowired
    private IAgendaService agendaService;

    @GetMapping({"", "/", "/lista"})
    public String listar(
            @RequestParam(name = "buscador", required = false) String buscador,
            Model model) {

        model.addAttribute("listaInscripciones", buscador == null || buscador.isBlank()
                ? inscripcionService.buscarTodasInscripciones()
                : inscripcionService.buscarInscripciones(buscador));

        model.addAttribute("listaSolicitudesPendientes",
                inscripcionService.buscarSolicitudesPendientes());

        model.addAttribute("buscador", buscador == null ? "" : buscador);
        model.addAttribute("activeTab", "inscripciones");

        return "inscripcion/listaInscripcion";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(name = "buscarEstudiante", required = false) String buscarEstudiante,
            @RequestParam(name = "idEvento", required = false) Integer idEvento,
            Authentication authentication, Model model) {
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
        boolean esEstudiante = actual != null && actual.getTipoUsuario() == Usuario.TipoUsuario.ESTUDIANTE;

        model.addAttribute("listaEvento", inscripcionService.buscarEventosDisponibles());

        LocalDateTime ahora = LocalDateTime.now(
                ZoneId.of("America/Mexico_City"));

        DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter formatoHora = DateTimeFormatter.ofPattern("HH:mm");

        Map<Integer, String> programacionPorEvento = agendaService.buscarTodasAgenda()
                .stream()
                .filter(a -> a.getEvento() != null)
                .filter(a -> a.getEstadoDisponibilidad() == Agenda.Disponibilidad.DISPONIBLE)
                .filter(a -> a.getFechaFin() != null && a.getHoraFin() != null)
                .filter(a -> LocalDateTime.of(a.getFechaFin(), a.getHoraFin()).isAfter(ahora))
                .collect(Collectors.groupingBy(
                        a -> a.getEvento().getIdEvento(),
                        Collectors.mapping(
                                a -> a.getFechaInicio().format(formatoFecha)
                                        + " | "
                                        + a.getHoraInicio().format(formatoHora)
                                        + " - "
                                        + a.getHoraFin().format(formatoHora),
                                Collectors.joining(" / ")
                        )
                ));

        model.addAttribute("programacionPorEvento", programacionPorEvento);
        model.addAttribute("listaEstudiante", esEstudiante || buscarEstudiante == null
                ? java.util.List.of() : usuarioService.buscarPersonasPorLike(buscarEstudiante));
        model.addAttribute("buscarEstudiante", buscarEstudiante == null ? "" : buscarEstudiante);
        model.addAttribute("esEstudiante", esEstudiante);
        model.addAttribute("usuarioActual", actual);
        model.addAttribute("idEventoSeleccionado", idEvento);
        model.addAttribute("activeTab", "inscripciones");
        return "inscripcion/formInscripcion";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam("idEvento") int idEvento,
            @RequestParam(name = "idUsuario", required = false) Integer idUsuario,
            Authentication authentication, RedirectAttributes attributes) {
        try {
            Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());
            int idDestino;
            if (actual != null && actual.getTipoUsuario() == Usuario.TipoUsuario.ESTUDIANTE) {
                // El estudiante solamente puede inscribirse a sí mismo.
                idDestino = actual.getIdUsuario();
            } else {
                if (actual == null || (actual.getTipoUsuario() != Usuario.TipoUsuario.ORGANIZADOR
                        && actual.getTipoUsuario() != Usuario.TipoUsuario.ADMINISTRADOR)) {
                    throw new IllegalArgumentException("No tienes permisos para registrar a otra persona.");
                }
                if (idUsuario == null) throw new IllegalArgumentException("Busca y selecciona un estudiante, docente o invitado.");
                idDestino = idUsuario;
            }

            var inscripcion = inscripcionService.registrarInscripcion(idEvento, idDestino);
            if (inscripcion.getEstado() == tspw.aasm.model.Inscripcion.EstadoInscripcion.INSCRITO) {
                attributes.addFlashAttribute("msg", "Inscripción confirmada. Se generaron sus asistencias y códigos QR por fecha.");
            } else {
                attributes.addFlashAttribute("msg", "El cupo está completo. La persona quedó en lista de espera según la fecha y hora de registro.");
            }
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/inscripciones/nuevo?idEvento=" + idEvento;
        }
        return "redirect:/inscripciones/mis-inscripciones";
    }

    @PostMapping("/solicitar")
    public String solicitar(
            @RequestParam("idEvento") int idEvento,
            Authentication authentication,
            RedirectAttributes attributes) {

        try {
            Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());

            if (actual == null) {
                throw new IllegalArgumentException("No se encontró el usuario.");
            }

            if (actual.getTipoUsuario() != Usuario.TipoUsuario.INVITADO) {
                throw new IllegalArgumentException("Solo los invitados pueden solicitar inscripción.");
            }

            Inscripcion solicitud = inscripcionService.solicitarInscripcion(
                    idEvento, actual.getIdUsuario());

            attributes.addFlashAttribute("msg",
                    "¡Solicitud enviada correctamente! Está pendiente de aprobación.");

        } catch (Exception e) {
            e.printStackTrace();
            attributes.addFlashAttribute("error",
                    "No se pudo enviar la solicitud: " + e.getMessage());
        }

        return "redirect:/inscripciones/mis-inscripciones";
    }

    @PostMapping("/aprobar")
    public String aprobar(
            @RequestParam("id") int id,
            RedirectAttributes attributes) {

        try {
            inscripcionService.aprobarSolicitud(id);
            attributes.addFlashAttribute("msg", "La solicitud fue aprobada correctamente.");

        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/inscripciones/lista";
    }

    @PostMapping("/rechazar")
    public String rechazar(
            @RequestParam("id") int id,
            RedirectAttributes attributes) {

        try {
            inscripcionService.rechazarSolicitud(id);
            attributes.addFlashAttribute("msg", "La solicitud fue rechazada.");

        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/inscripciones/lista";
    }
    @GetMapping("/mis-inscripciones")
    public String misInscripciones(Authentication authentication, Model model) {
        Usuario actual = usuarioService.buscarUsuarioPorUsername(authentication.getName());

        model.addAttribute("listaInscripciones", actual == null
                ? java.util.List.of()
                : inscripcionService.buscarInscripcionesPorUsuario(actual.getIdUsuario()));

        model.addAttribute("activeTab", "mis-inscripciones");
        return "inscripcion/misInscripciones";
    }

    @PostMapping("/cancelar")
    public String cancelar(@RequestParam("id") int id, RedirectAttributes attributes) {
        try {
            inscripcionService.cancelarInscripcion(id);
            attributes.addFlashAttribute("msg", "Inscripción cancelada. Si liberó un cupo, se promovió automáticamente al primer lugar de la lista de espera.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inscripciones/lista";
    }
}
