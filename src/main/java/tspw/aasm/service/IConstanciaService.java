package tspw.aasm.service;

import java.util.List;
import tspw.aasm.model.Constancia;

public interface IConstanciaService {
    List<Constancia> generarPorEvento(int idEvento);
    List<Constancia> buscarPorUsuario(int idUsuario);
}
