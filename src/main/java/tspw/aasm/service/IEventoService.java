package tspw.aasm.service;

import java.util.List;

import tspw.aasm.model.Evento;

public interface IEventoService {

    List<Evento> buscarTodosEventos();
    
    List<Evento> buscarEventos(String texto);
    
    Evento buscarEventoPorId(int idEvento);
    
    void guardarEvento(Evento evento);
    
    void eliminarEvento(int idEvento);
}
