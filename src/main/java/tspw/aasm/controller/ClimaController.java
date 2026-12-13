package tspw.aasm.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tspw.aasm.service.IClimaService;
import tspw.aasm.service.IEventoService;
import tspw.aasm.service.IAgendaService;

@Controller
@RequestMapping("/clima")
public class ClimaController {

    @Autowired private IClimaService climaService;
    @Autowired private IEventoService eventoService;
    @Autowired private IAgendaService agendaService;

    @GetMapping("/evento/{idEvento}")
    public String consultar(@PathVariable int idEvento,
            @RequestParam(name = "fecha", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fecha,
            Model model, RedirectAttributes attributes) {
        var evento = eventoService.buscarEventoPorId(idEvento);
        if (evento == null) {
            attributes.addFlashAttribute("error", "No se encontró el evento.");
            return "redirect:/evento/listarevento";
        }
        if (fecha == null) {
            LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
            fecha = agendaService.buscarTodasAgenda().stream()
                    .filter(a -> a.getEvento() != null && a.getEvento().getIdEvento().equals(idEvento))
                    .map(a -> a.getFechaInicio().isBefore(hoy) ? hoy : a.getFechaInicio())
                    .filter(f -> !f.isBefore(hoy)).sorted().findFirst().orElse(null);
        }
        try {
            if (fecha == null) throw new IllegalArgumentException("El evento no tiene una fecha futura en Agenda.");
            model.addAttribute("clima", climaService.consultarPronostico(idEvento, fecha));
            model.addAttribute("fechaSeleccionada", fecha);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("fechaSeleccionada", fecha);
        }
        model.addAttribute("evento", evento);
        model.addAttribute("hoy", LocalDate.now(ZoneId.of("America/Mexico_City")));
        return "clima/consultaClima";
    }
}
