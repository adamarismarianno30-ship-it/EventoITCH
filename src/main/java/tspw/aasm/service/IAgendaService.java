package tspw.aasm.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import tspw.aasm.model.Agenda;

public interface IAgendaService {

    List<Agenda> buscarTodasAgenda();
    
    List<Agenda> buscarAgenda(LocalDate fechaDesde, LocalDate fechaHasta,
            LocalDate fechaExacta, LocalTime horaExacta, LocalTime horaDesde,
            LocalTime horaHasta, String busqueda);
    
    Agenda buscarAgendaPorId(int idAgenda);
    
    void guardarAgenda(Agenda agenda);
    
    void eliminarAgenda(int idAgenda);
}
