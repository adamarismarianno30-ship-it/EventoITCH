package tspw.aasm.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.security.core.Authentication;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import tspw.aasm.model.Agenda;
import tspw.aasm.model.Espacio;
import tspw.aasm.model.Evento;
import tspw.aasm.service.IAgendaService;
import tspw.aasm.service.IEventoService;
import tspw.aasm.service.INotificacionService;
import tspw.aasm.service.ICodigoQRService;
import tspw.aasm.service.IEspacioService;

@Controller
@RequestMapping("/agenda")
public class AgendaController {

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private INotificacionService notificacionService;

    @Autowired
    private ICodigoQRService codigoQRService;

    @Autowired
    private IEspacioService espacioService;

    @GetMapping({"", "/"})
    public String inicioAgenda() {
        return "redirect:/agenda/listaragenda";
    }

    @GetMapping("/listaragenda")
    public String mostrarListaAgenda(
            @RequestParam(name = "fechaDesde", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fechaDesde,

            @RequestParam(name = "fechaHasta", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fechaHasta,

            @RequestParam(name = "fechaExacta", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fechaExacta,

            @RequestParam(name = "horaExacta", required = false)
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaExacta,

            @RequestParam(name = "horaDesde", required = false)
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaDesde,

            @RequestParam(name = "horaHasta", required = false)
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaHasta,

            @RequestParam(name = "busqueda", required = false) String busqueda,

            Authentication authentication,
            Model model) {

        List<Agenda> listaAgenda = agendaService.buscarAgenda(
                fechaDesde, fechaHasta, fechaExacta,
                horaExacta, horaDesde, horaHasta, busqueda);

        boolean puedeVerTodas = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMINISTRADOR")
                        || a.getAuthority().equals("ORGANIZADOR"));

        if (!puedeVerTodas) {
            LocalDateTime ahora = LocalDateTime.now(
                    ZoneId.of("America/Mexico_City"));

            listaAgenda = listaAgenda.stream()
                    .filter(a -> a.getEstadoDisponibilidad() == Agenda.Disponibilidad.DISPONIBLE)
                    .filter(a -> a.getFechaFin() != null && a.getHoraFin() != null)
                    .filter(a -> LocalDateTime.of(a.getFechaFin(), a.getHoraFin())
                            .isAfter(ahora))
                    .toList();
        }

        model.addAttribute("listaAgenda", listaAgenda);
        model.addAttribute("fechaDesde", fechaDesde);
        model.addAttribute("fechaHasta", fechaHasta);
        model.addAttribute("fechaExacta", fechaExacta);
        model.addAttribute("horaExacta", horaExacta);
        model.addAttribute("horaDesde", horaDesde);
        model.addAttribute("horaHasta", horaHasta);
        model.addAttribute("busqueda", busqueda == null ? "" : busqueda);
        model.addAttribute("activeTab", "agenda");

        return "agenda/listaAgenda";
    }
    @GetMapping("/crearagenda")
    public String crearAgenda(Model model) {
        prepararFormulario(new Agenda(), model);
        return "agenda/formAgenda";
    }

    @GetMapping("/editar/{id}")
    public String editarAgenda(@PathVariable("id") int idAgenda,
            Model model, RedirectAttributes attributes) {
        Agenda agenda = agendaService.buscarAgendaPorId(idAgenda);
        if (agenda == null) {
            attributes.addFlashAttribute("error", "No se encontró la agenda solicitada.");
            return "redirect:/agenda/listaragenda";
        }
        prepararFormulario(agenda, model);
        return "agenda/formAgenda";
    }

    private void prepararFormulario(Agenda agenda, Model model) {
        model.addAttribute("agenda", agenda);
        model.addAttribute("listaEvento", eventoService.buscarTodosEventos());
        model.addAttribute("listaEspacio", espacioService.buscarEspaciosDisponibles());
        model.addAttribute("hoy", LocalDate.now(java.time.ZoneId.of("America/Mexico_City")));
        model.addAttribute("activeTab", "agenda");
    }

    @PostMapping("/guardar")
    public String guardarAgenda(Agenda agenda,
            @RequestParam("idEvento") Integer idEvento,
            @RequestParam("idEspacio") Integer idEspacio,
            RedirectAttributes attributes) {

        Evento evento = eventoService.buscarEventoPorId(idEvento);

        if (evento == null || evento.getEstatus() == null || evento.getEstatus() != 1) {
            attributes.addFlashAttribute("error", "Selecciona un evento activo.");

            return agenda.getIdAgenda() == null
                    ? "redirect:/agenda/crearagenda"
                    : "redirect:/agenda/editar/" + agenda.getIdAgenda();
        }

        // El evento propone su espacio asignado, pero organización puede seleccionar otro.
        Espacio espacio = espacioService.buscarEspacioPorId(idEspacio);

        if (espacio == null
                || espacio.getEstatus() == null
                || espacio.getEstatus() != 1
                || espacio.getEstado() != Espacio.EstadoEspacio.DISPONIBLE) {

            attributes.addFlashAttribute("error",
                    "Selecciona un espacio activo y disponible para esta agenda.");

            return agenda.getIdAgenda() == null
                    ? "redirect:/agenda/crearagenda"
                    : "redirect:/agenda/editar/" + agenda.getIdAgenda();
        }

        Agenda anterior = agenda.getIdAgenda() == null
                ? null
                : agendaService.buscarAgendaPorId(agenda.getIdAgenda());
        Integer eventoAnteriorId = anterior == null || anterior.getEvento() == null
                ? null : anterior.getEvento().getIdEvento();

        // Se guarda el espacio elegido, que puede ser distinto al del evento.
        agenda.setEvento(evento);
        agenda.setEspacio(espacio);

        try {
            agendaService.guardarAgenda(agenda);

            String hostActual = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
            if (eventoAnteriorId != null && !eventoAnteriorId.equals(idEvento)) {
                Evento eventoAnterior = eventoService.buscarEventoPorId(eventoAnteriorId);
                if (eventoAnterior != null) {
                    notificacionService.notificarInscritosEvento(eventoAnteriorId,
                            "Cambio en la agenda del evento",
                            "Se retiró o reasignó una fecha de la programación de '" + eventoAnterior.getTitulo()
                                    + "'. Consulta la agenda actualizada.");
                }
                codigoQRService.regenerarPorEvento(eventoAnteriorId, hostActual);
            }
            if (anterior != null) {
                notificacionService.notificarInscritosEvento(idEvento,
                        "Cambio en la agenda del evento",
                        "Se modificó la programación del evento '" + evento.getTitulo()
                                + "'. Consulta nuevamente la fecha, horario y espacio asignados.");
            }
            codigoQRService.regenerarPorEvento(idEvento, hostActual);

            attributes.addFlashAttribute("msg",
                    "Agenda guardada correctamente.");

            return "redirect:/agenda/listaragenda";

        } catch (IllegalArgumentException e) {

            attributes.addFlashAttribute("error", e.getMessage());

        } catch (Exception e) {

            attributes.addFlashAttribute("error",
                    "No fue posible guardar la agenda: " + e.getMessage());
        }

        return agenda.getIdAgenda() == null
                ? "redirect:/agenda/crearagenda"
                : "redirect:/agenda/editar/" + agenda.getIdAgenda();
    }

    @GetMapping("/detalle/{id}")
    public String verDetalleAgenda(@PathVariable("id") int idAgenda,
            Model model, RedirectAttributes attributes) {
        Agenda agenda = agendaService.buscarAgendaPorId(idAgenda);
        if (agenda == null) {
            attributes.addFlashAttribute("error", "No se encontró la agenda solicitada.");
            return "redirect:/agenda/listaragenda";
        }
        model.addAttribute("agenda", agenda);
        model.addAttribute("activeTab", "agenda");
        return "agenda/detalleAgenda";
    }

    @GetMapping("/eliminar/{id}")
    public String eliminarAgenda(@PathVariable("id") int idAgenda,
            RedirectAttributes attributes) {
        Agenda agenda = agendaService.buscarAgendaPorId(idAgenda);
        if (agenda != null && agenda.getEvento() != null) {
            notificacionService.notificarInscritosEvento(agenda.getEvento().getIdEvento(),
                    "Cambio en la agenda del evento",
                    "Se modificó o retiró una fecha de la programación de '" + agenda.getEvento().getTitulo()
                            + "'. Consulta la agenda actualizada.");
        }
        agendaService.eliminarAgenda(idAgenda);
        if (agenda != null && agenda.getEvento() != null) {
            codigoQRService.regenerarPorEvento(agenda.getEvento().getIdEvento(),
                    ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString());
        }
        attributes.addFlashAttribute("msg", "Registro de agenda desactivado correctamente.");
        return "redirect:/agenda/listaragenda";
    }
}
