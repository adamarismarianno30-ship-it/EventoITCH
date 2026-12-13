package tspw.aasm.service.jpa;

import java.util.Comparator;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

import tspw.aasm.Repository.EventoRepository;
import tspw.aasm.Repository.AgendaRepository;
import tspw.aasm.model.Agenda;
import tspw.aasm.model.Evento;
import tspw.aasm.service.IEventoService;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

@Service
@Primary
@Transactional
public class EventoServiceJpa implements IEventoService {

    @Autowired
    private EventoRepository repoEvento;

    @Autowired
    private AgendaRepository repoAgenda;

    /**
     * Cada día revisa la agenda. Cuando todas las fechas activas de un evento
     * ya pasaron, finaliza el evento y marca sus agendas como NO_DISPONIBLE.
     */
    @Scheduled(cron = "0 * * * * *", zone = "America/Mexico_City")
    public void actualizarEventosVencidos() {

        LocalDateTime ahora = LocalDateTime.now(ZoneId.of("America/Mexico_City"));

        List<Agenda> agendas = repoAgenda.findAll();

        for (Agenda agenda : agendas) {

            if (Integer.valueOf(1).equals(agenda.getEstatus())
                    && agenda.getFechaFin() != null
                    && agenda.getHoraFin() != null) {

                LocalDateTime fechaHoraFin = LocalDateTime.of(
                        agenda.getFechaFin(),
                        agenda.getHoraFin()
                );

                if (!fechaHoraFin.isAfter(ahora)
                        && agenda.getEstadoDisponibilidad() != Agenda.Disponibilidad.NO_DISPONIBLE) {

                    agenda.setEstadoDisponibilidad(Agenda.Disponibilidad.NO_DISPONIBLE);
                    repoAgenda.save(agenda);
                }
            }
        }
    }
    @Override
    public List<Evento> buscarTodosEventos() {
        actualizarEventosVencidos();
        return repoEvento.findAll().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))
                .sorted((a, b) -> a.getIdEvento()
                        .compareTo(b.getIdEvento()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Evento> buscarEventos(String texto) {
        actualizarEventosVencidos();
        String filtro = texto == null ? "" : texto.trim().toLowerCase();

        return repoEvento.findAll().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))
                .filter(e ->
                        String.valueOf(e.getIdEvento()).contains(filtro)
                        || (e.getTitulo() != null
                                && e.getTitulo().toLowerCase().contains(filtro))
                        || (e.getEspacio() != null
                                && e.getEspacio().getNombre() != null
                                && e.getEspacio().getNombre().toLowerCase().contains(filtro)))
                .sorted(Comparator.comparing(
                        Evento::getIdEvento,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public Evento buscarEventoPorId(int idEvento) {
        return repoEvento.findById(idEvento).orElse(null);
    }

    @Override
    public void guardarEvento(Evento evento) {
        if (evento.getIdEvento() == null
                && evento.getTitulo() != null
                && evento.getOrganizador() != null) {

            Evento existente = repoEvento.findAll().stream()
                    .filter(e -> e.getTitulo() != null
                            && e.getOrganizador() != null
                            && e.getTitulo().equalsIgnoreCase(evento.getTitulo().trim())
                            && e.getOrganizador().equalsIgnoreCase(evento.getOrganizador().trim()))
                    .findFirst()
                    .orElse(null);

            if (existente != null) {
                evento.setIdEvento(existente.getIdEvento());
            }
        }

        if (evento.getEstado() == null) {
            evento.setEstado(Evento.EstadoEvento.PROGRAMADO);
        }

        evento.setEstatus(1);
        repoEvento.save(evento);
    }

    @Override
    public void eliminarEvento(int idEvento) {
        repoEvento.findById(idEvento).ifPresent(evento -> {
            evento.setEstatus(0);
            repoEvento.save(evento);
        });
    }
}