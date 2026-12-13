package tspw.aasm.controller;

import java.time.ZoneId;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import tspw.aasm.model.Agenda;
import tspw.aasm.model.Categoria;
import tspw.aasm.model.Espacio;
import tspw.aasm.model.Evento;
import tspw.aasm.service.IAgendaService;
import tspw.aasm.service.ICategoriaService;
import tspw.aasm.service.ICodigoQRService;
import tspw.aasm.service.IEspacioService;
import tspw.aasm.service.IEventoService;
import tspw.aasm.service.INotificacionService;

@Controller
@RequestMapping("/evento")
public class EventoController {

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private INotificacionService notificacionService;

    @Autowired
    private ICodigoQRService codigoQRService;

    @Autowired
    private ICategoriaService categoriaService;

    @Autowired
    private IEspacioService espacioService;

    @GetMapping({"", "/"})
    public String inicioEvento() {
        return "redirect:/evento/listarevento";
    }

    @GetMapping("/listarevento")
    public String mostrarListaEvento(
            @RequestParam(name = "buscador", required = false) String buscador,
            Authentication authentication, Model model) {
        boolean publico = authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName());
        List<Evento> lista = (buscador == null || buscador.isBlank())
                ? eventoService.buscarTodosEventos()
                : eventoService.buscarEventos(buscador);
        boolean esOrganizador = !publico && authentication.getAuthorities().stream()
                .anyMatch(a -> "ORGANIZADOR".equals(a.getAuthority())
                        || "ADMINISTRADOR".equals(a.getAuthority()));

        // Los administradores y organizadores consultan el catálogo completo de eventos activos.
        // Los demás perfiles y las visitas públicas solo consultan eventos con una agenda
        // disponible que ya tenga fecha y horario programados y que no haya terminado.
        var agendasParaMostrar = agendaService.buscarTodasAgenda();
        LocalDateTime ahora = LocalDateTime.now(
                ZoneId.of("America/Mexico_City"));

        List<Agenda> agendasProgramadasDisponibles = agendasParaMostrar.stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                .filter(a -> a.getEvento() != null
                        && Integer.valueOf(1).equals(a.getEvento().getEstatus()))
                .filter(a -> a.getEvento().getEstado() != Evento.EstadoEvento.CANCELADO
                        && a.getEvento().getEstado() != Evento.EstadoEvento.FINALIZADO)
                .filter(a -> a.getEstadoDisponibilidad() == Agenda.Disponibilidad.DISPONIBLE)
                .filter(a -> a.getFechaInicio() != null
                        && a.getFechaFin() != null
                        && a.getHoraInicio() != null
                        && a.getHoraFin() != null)
                .filter(a -> LocalDateTime.of(a.getFechaFin(), a.getHoraFin()).isAfter(ahora))
                .toList();

        Set<Integer> eventosConAgendaDisponible = agendasProgramadasDisponibles.stream()
                .map(a -> a.getEvento().getIdEvento())
                .collect(Collectors.toSet());

        if (!esOrganizador) {
            lista = lista.stream()
                    .filter(e -> e.getEstado() != Evento.EstadoEvento.CANCELADO
                            && e.getEstado() != Evento.EstadoEvento.FINALIZADO)
                    .filter(e -> eventosConAgendaDisponible.contains(e.getIdEvento()))
                    .toList();
        }

        if (publico) {
            model.addAttribute("consultaPublica", true);
        }

        // Administración y organización conservan todas las agendas activas en la tabla.
        // Para el resto, se muestran únicamente las fechas programadas disponibles.
        List<Agenda> agendasVisibles = esOrganizador
                ? agendasParaMostrar
                : agendasProgramadasDisponibles;
        Map<Integer, List<Agenda>> agendasPorEvento = agendasVisibles.stream()
                .filter(a -> a.getEvento() != null)
                .collect(Collectors.groupingBy(
                        a -> a.getEvento().getIdEvento()));

        model.addAttribute("agendasPorEvento", agendasPorEvento);
        model.addAttribute("eventosConAgendaDisponible", eventosConAgendaDisponible);
        model.addAttribute("listaEvento", lista);
        model.addAttribute("listaAgenda", agendaService.buscarTodasAgenda());
        model.addAttribute("buscador", buscador == null ? "" : buscador);
        model.addAttribute("activeTab", "evento");
        model.addAttribute("esDocente", !publico && authentication.getAuthorities().stream()
                .anyMatch(a -> "DOCENTE".equals(a.getAuthority())));
        model.addAttribute("esOrganizador", !publico && authentication.getAuthorities().stream()
                .anyMatch(a -> "ORGANIZADOR".equals(a.getAuthority())
                        || "ADMINISTRADOR".equals(a.getAuthority())));
        model.addAttribute("esEstudiante", !publico && authentication.getAuthorities().stream()
                .anyMatch(a -> "ESTUDIANTE".equals(a.getAuthority())));
        model.addAttribute("esInvitado", !publico && authentication.getAuthorities().stream()
                .anyMatch(a -> "INVITADO".equals(a.getAuthority())));

        return "evento/listaEvento";
    }

    @GetMapping("/creareventos")
    public String crearEvento(Model model) {
        prepararFormulario(new Evento(), model);
        return "evento/formEvento";
    }

    @GetMapping("/editar/{id}")
    public String editarEvento(@PathVariable("id") int idEvento, Model model,
            RedirectAttributes attributes) {
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        if (evento == null) {
            attributes.addFlashAttribute("error", "No se encontró el evento solicitado.");
            return "redirect:/evento/listarevento";
        }
        prepararFormulario(evento, model);
        return "evento/formEvento";
    }

    private void prepararFormulario(Evento evento, Model model) {
        model.addAttribute("evento", evento);
        model.addAttribute("listaCategoria", categoriaService.buscarTodasCategoria());
        model.addAttribute("listaEspacio", espacioService.buscarEspaciosDisponibles());
        model.addAttribute("estadosEvento", Evento.EstadoEvento.values());
        model.addAttribute("activeTab", "evento");
    }

    @PostMapping("/guardar")
    public String guardarEvento(Evento evento,
            @RequestParam("idCategoria") Integer idCategoria,
            @RequestParam("idEspacio") Integer idEspacio,
            RedirectAttributes attributes) {
        Categoria categoria = categoriaService.buscarcategoriaPorId(idCategoria);
        Espacio espacio = espacioService.buscarEspacioPorId(idEspacio);

        if (categoria == null || categoria.getEstado() == null || categoria.getEstado() != 1) {
            attributes.addFlashAttribute("error", "Selecciona una categoría activa.");
            return evento.getIdEvento() == null
                    ? "redirect:/evento/creareventos"
                    : "redirect:/evento/editar/" + evento.getIdEvento();
        }
        if (espacio == null || espacio.getEstatus() == null || espacio.getEstatus() != 1
                || espacio.getEstado() != Espacio.EstadoEspacio.DISPONIBLE) {
            attributes.addFlashAttribute("error", "Selecciona un espacio activo y disponible.");
            return evento.getIdEvento() == null
                    ? "redirect:/evento/creareventos"
                    : "redirect:/evento/editar/" + evento.getIdEvento();
        }
        if (evento.getCupoMaximo() == null || evento.getCupoMaximo() < 1) {
            attributes.addFlashAttribute("error", "El cupo máximo debe ser mayor que cero.");
            return evento.getIdEvento() == null
                    ? "redirect:/evento/creareventos"
                    : "redirect:/evento/editar/" + evento.getIdEvento();
        }

        if (evento.getPorcentajeAsistencia() == null
                || evento.getPorcentajeAsistencia().compareTo(java.math.BigDecimal.ZERO) < 0
                || evento.getPorcentajeAsistencia().compareTo(new java.math.BigDecimal("100")) > 0) {
            attributes.addFlashAttribute("error", "El porcentaje de asistencia debe estar entre 0 y 100.");
            return evento.getIdEvento() == null
                    ? "redirect:/evento/creareventos"
                    : "redirect:/evento/editar/" + evento.getIdEvento();
        }

        Evento anterior = evento.getIdEvento() == null ? null : eventoService.buscarEventoPorId(evento.getIdEvento());
        evento.setCategoria(categoria);
        evento.setEspacio(espacio);
        try {
            eventoService.guardarEvento(evento);
            if (anterior != null) {
                String tituloAviso = evento.getEstado() == Evento.EstadoEvento.CANCELADO
                        ? "Evento cancelado" : "Actualización de evento";
                String mensajeAviso = evento.getEstado() == Evento.EstadoEvento.CANCELADO
                        ? "El evento '" + evento.getTitulo() + "' fue cancelado. Consulta la información con el organizador."
                        : "El evento '" + evento.getTitulo() + "' fue actualizado. Consulta nuevamente sus datos y programación.";
                notificacionService.notificarInscritosEvento(evento.getIdEvento(), tituloAviso, mensajeAviso);
                if (evento.getEstado() == Evento.EstadoEvento.CANCELADO) {
                    codigoQRService.invalidarPorEvento(evento.getIdEvento());
                } else {
                    codigoQRService.regenerarPorEvento(evento.getIdEvento(),
                            ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString());
                }
            }
            attributes.addFlashAttribute("msg", "Evento guardado correctamente.");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", "No fue posible guardar el evento: " + e.getMessage());
        }
        return "redirect:/evento/listarevento";
    }

    @GetMapping("/detalle/{id}")
    public String verDetalleEvento(@PathVariable("id") int idEvento,
            Authentication authentication, Model model, RedirectAttributes attributes) {
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        if (evento == null || !Integer.valueOf(1).equals(evento.getEstatus())) {
            attributes.addFlashAttribute("error", "No se encontró el evento solicitado.");
            return "redirect:/evento/listarevento";
        }

        boolean publico = authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName());
        boolean esOrganizador = !publico && authentication.getAuthorities().stream()
                .anyMatch(a -> "ORGANIZADOR".equals(a.getAuthority())
                        || "ADMINISTRADOR".equals(a.getAuthority()));

        if (!esOrganizador) {
            LocalDateTime ahora = LocalDateTime.now(
                    ZoneId.of("America/Mexico_City"));
            boolean tieneAgendaDisponible = agendaService.buscarTodasAgenda().stream()
                    .filter(a -> a.getEvento() != null
                            && a.getEvento().getIdEvento().equals(evento.getIdEvento()))
                    .filter(a -> a.getEstadoDisponibilidad() == Agenda.Disponibilidad.DISPONIBLE)
                    .filter(a -> a.getFechaInicio() != null
                            && a.getFechaFin() != null
                            && a.getHoraInicio() != null
                            && a.getHoraFin() != null)
                    .anyMatch(a -> LocalDateTime.of(a.getFechaFin(), a.getHoraFin())
                            .isAfter(ahora));

            if (evento.getEstado() == Evento.EstadoEvento.CANCELADO
                    || evento.getEstado() == Evento.EstadoEvento.FINALIZADO
                    || !tieneAgendaDisponible) {
                attributes.addFlashAttribute("error",
                        "Este evento no tiene una programación disponible para consulta.");
                return "redirect:/evento/listarevento";
            }
        }

        model.addAttribute("evento", evento);
        model.addAttribute("activeTab", "evento");
        return "evento/detalleEvento";
    }

    @GetMapping("/eliminar/{id}")
    public String eliminarEvento(@PathVariable("id") int idEvento,
            RedirectAttributes attributes) {
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        if (evento != null) {
            notificacionService.notificarInscritosEvento(idEvento, "Evento desactivado",
                    "El evento '" + evento.getTitulo() + "' fue desactivado.");
        }
        eventoService.eliminarEvento(idEvento);
        codigoQRService.invalidarPorEvento(idEvento);
        attributes.addFlashAttribute("msg", "Evento desactivado correctamente.");
        return "redirect:/evento/listarevento";
    }
}
