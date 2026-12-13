package tspw.aasm.service;

import java.time.LocalDate;
import tspw.aasm.model.Clima;

public interface IClimaService {
    Clima consultarPronostico(int idEvento, LocalDate fecha);
}
