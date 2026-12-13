
package tspw.aasm.controller;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import tspw.aasm.model.Agenda;
import tspw.aasm.model.Evento;
import tspw.aasm.service.IAgendaService;
import tspw.aasm.service.ICategoriaService;
import tspw.aasm.service.IEspacioService;
import tspw.aasm.service.IEventoService;

@Controller
public class InicioController {

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private ICategoriaService categoriaService;

    @Autowired
    private IEspacioService espacioService;

    @Autowired
    private IAgendaService agendaService;

    @GetMapping("/")
    public String inicio(Authentication authentication, Model model) {

        // Obtener los registros activos.
        var eventosActivos = eventoService.buscarTodosEventos().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))
                .toList();

        var categoriasActivas = categoriaService.buscarTodasCategoria();

        var espaciosActivos = espacioService.buscarTodosEspacios();

        var agendasActivas = agendaService.buscarTodasAgenda();

        // Contadores de los módulos.
        model.addAttribute("totalCategorias", categoriasActivas.size());
        model.addAttribute("totalEspacios", espaciosActivos.size());

        model.addAttribute("totalAgenda", agendasActivas.stream()
                .filter(a -> a.getEstadoDisponibilidad()
                        == Agenda.Disponibilidad.DISPONIBLE)
                .count());

        // Próximos eventos: este apartado se calcula igual para todos los perfiles,
        // incluidos ADMINISTRADOR y ORGANIZADOR.
        LocalDateTime ahora = LocalDateTime.now(
                ZoneId.of("America/Mexico_City"));

        // Una agenda cuenta como próxima cuando tiene fecha y horario capturados
        // y su fecha/hora de finalización todavía no ha pasado.
        var agendasProgramadas = agendasActivas.stream()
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

        List<Evento> eventosProximos = eventosActivos.stream()
                .filter(e -> e.getEstado() != Evento.EstadoEvento.CANCELADO
                        && e.getEstado() != Evento.EstadoEvento.FINALIZADO)
                .filter(e -> agendasProgramadas.stream().anyMatch(a ->
                        a.getEvento().getIdEvento().equals(e.getIdEvento())))
                .toList();
     // Contar únicamente los eventos que tienen agenda programada.
        model.addAttribute("totalEventos", eventosProximos.size());

        model.addAttribute("eventosProximos", eventosProximos);
        model.addAttribute("agendasEventosInicio", agendasProgramadas.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        a -> a.getEvento().getIdEvento())));
        boolean esOrganizador = authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                        .anyMatch(a -> "ORGANIZADOR".equals(a.getAuthority())
                                || "ADMINISTRADOR".equals(a.getAuthority()));
        model.addAttribute("esOrganizador", esOrganizador);
        model.addAttribute("activeTab", "inicio");

        return "inicio";
    }
}
