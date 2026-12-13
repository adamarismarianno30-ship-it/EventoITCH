
package tspw.aasm.service;

import java.util.List;
import tspw.aasm.model.Inscripcion;
import tspw.aasm.model.Evento;

public interface IInscripcionService {

    List<Inscripcion> buscarTodasInscripciones();

    List<Inscripcion> buscarInscripciones(String texto);

    List<Inscripcion> buscarInscripcionesPorUsuario(int idUsuario);

    Inscripcion buscarInscripcionPorId(int idInscripcion);

    Inscripcion registrarInscripcion(int idEvento, int idUsuario);

    Inscripcion solicitarInscripcion(int idEvento, int idUsuario);

    List<Inscripcion> buscarSolicitudesPendientes();
    List<Evento> buscarEventosDisponibles();

    void aprobarSolicitud(int idInscripcion);

    void rechazarSolicitud(int idInscripcion);

    void cancelarInscripcion(int idInscripcion);

    long contarInscritos(int idEvento);

    long contarEnEspera(int idEvento);
}
