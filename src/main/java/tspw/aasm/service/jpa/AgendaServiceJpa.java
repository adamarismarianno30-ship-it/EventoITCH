package tspw.aasm.service.jpa;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tspw.aasm.Repository.AgendaRepository;
import tspw.aasm.Repository.DiaExcepcionRepository;
import tspw.aasm.model.Agenda;
import tspw.aasm.service.IAgendaService;

@Service
@Primary
@Transactional
public class AgendaServiceJpa implements IAgendaService {

    @Autowired
    private AgendaRepository repoAgenda;

    @Autowired
    private DiaExcepcionRepository repoDiaExcepcion;

    @Override
    @Transactional(readOnly = true)
    public List<Agenda> buscarTodasAgenda() {
        return repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                .sorted((a, b) -> {
                    int resultado = a.getFechaInicio().compareTo(b.getFechaInicio());
                    if (resultado == 0) {
                        resultado = a.getHoraInicio().compareTo(b.getHoraInicio());
                    }
                    return resultado;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Agenda> buscarAgenda(LocalDate fechaDesde, LocalDate fechaHasta,
            LocalDate fechaExacta, LocalTime horaExacta, LocalTime horaDesde,
            LocalTime horaHasta, String busqueda) {

        String texto = busqueda == null ? "" : busqueda.trim().toLowerCase();

        return repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                // el periodo de Agenda debe cruzarse con las fechas indicadas en el filtro
                .filter(a -> fechaDesde == null || !a.getFechaFin().isBefore(fechaDesde))
                .filter(a -> fechaHasta == null || !a.getFechaInicio().isAfter(fechaHasta))
                .filter(a -> fechaExacta == null ||
                        (!fechaExacta.isBefore(a.getFechaInicio()) && !fechaExacta.isAfter(a.getFechaFin())))
                .filter(a -> horaExacta == null ||
                        (!a.getHoraInicio().isAfter(horaExacta)
                        && !a.getHoraFin().isBefore(horaExacta)))
                .filter(a -> horaDesde == null || a.getHoraFin().isAfter(horaDesde))
                .filter(a -> horaHasta == null || a.getHoraInicio().isBefore(horaHasta))
                .filter(a -> texto.isEmpty()
                        || (a.getEvento() != null
                            && a.getEvento().getTitulo().toLowerCase().contains(texto))
                        || (a.getEspacio() != null
                            && a.getEspacio().getNombre().toLowerCase().contains(texto)))
                .sorted((a, b) -> {
                    int resultado = a.getFechaInicio().compareTo(b.getFechaInicio());
                    if (resultado == 0) {
                        resultado = a.getHoraInicio().compareTo(b.getHoraInicio());
                    }
                    return resultado;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Agenda buscarAgendaPorId(int idAgenda) {
        Optional<Agenda> optional = repoAgenda.findById(idAgenda);
        if (optional.isPresent()) return optional.get();
        return null;
    }

    @Override
    public void guardarAgenda(Agenda agenda) {

        if (agenda.getEvento() == null || agenda.getEvento().getIdEvento() == null
                || agenda.getEspacio() == null || agenda.getEspacio().getIdEspacio() == null) {
            throw new IllegalArgumentException("Selecciona un evento y un espacio.");
        }

        if (agenda.getFechaInicio() == null
                || agenda.getHoraInicio() == null
                || agenda.getHoraFin() == null) {
            throw new IllegalArgumentException(
                    "La fecha de inicio y las horas son obligatorias.");
        }

        // si no se captura fecha de fin, se utiliza la fecha de inicio
        if (agenda.getFechaFin() == null) {
            agenda.setFechaFin(agenda.getFechaInicio());
        }

        LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
        if (agenda.getFechaInicio().isBefore(hoy) || agenda.getFechaFin().isBefore(hoy)) {
            throw new IllegalArgumentException("No se pueden agendar eventos en fechas pasadas.");
        }

        // Los sábados y domingos requieren una excepción habilitada por administración.
        for (LocalDate fecha = agenda.getFechaInicio(); !fecha.isAfter(agenda.getFechaFin()); fecha = fecha.plusDays(1)) {
            boolean finDeSemana = fecha.getDayOfWeek() == java.time.DayOfWeek.SATURDAY
                    || fecha.getDayOfWeek() == java.time.DayOfWeek.SUNDAY;
            boolean excepcion = repoDiaExcepcion.findByFecha(fecha)
                    .map(d -> Boolean.TRUE.equals(d.getHabilitado())).orElse(false);
            if (finDeSemana && !excepcion) {
                throw new IllegalArgumentException("La fecha " + fecha + " cae en sábado o domingo y requiere autorización del administrador.");
            }
        }

        // validar que la fecha final no sea anterior a la inicial
        if (agenda.getFechaFin().isBefore(agenda.getFechaInicio())) {
            throw new IllegalArgumentException(
                    "La fecha final no puede ser anterior a la fecha de inicio.");
        }

        if (!agenda.getHoraFin().isAfter(agenda.getHoraInicio())) {
            throw new IllegalArgumentException("La hora final debe ser posterior a la hora de inicio.");
        }

        boolean traslape = repoAgenda.findAll().stream()
                .filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
                .filter(a -> a.getEspacio() != null
                        && a.getEspacio().getIdEspacio().equals(agenda.getEspacio().getIdEspacio()))
                .filter(a -> a.getFechaInicio() != null && a.getFechaFin() != null)
                .filter(a -> !a.getFechaFin().isBefore(agenda.getFechaInicio())
                        && !a.getFechaInicio().isAfter(agenda.getFechaFin()))
                .filter(a -> !Objects.equals(a.getIdAgenda(), agenda.getIdAgenda()))
                .anyMatch(a -> a.getHoraInicio().isBefore(agenda.getHoraFin())
                        && a.getHoraFin().isAfter(agenda.getHoraInicio()));

        if (traslape) {
            throw new IllegalArgumentException("El espacio seleccionado ya tiene una agenda en alguna fecha de ese periodo y horario.");
        }

        if (agenda.getEstadoDisponibilidad() == null) {
            agenda.setEstadoDisponibilidad(Agenda.Disponibilidad.DISPONIBLE);
        }

        agenda.setEstatus(1);
        repoAgenda.save(agenda);
    }

    @Override
    public void eliminarAgenda(int idAgenda) {
        Optional<Agenda> optional = repoAgenda.findById(idAgenda);
        if (optional.isPresent()) {
            Agenda agenda = optional.get();
            agenda.setEstatus(0);
            repoAgenda.save(agenda);
        }
    }
}
