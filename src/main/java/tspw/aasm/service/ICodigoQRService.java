package tspw.aasm.service;

import java.util.List;
import tspw.aasm.model.CodigoQR;
import tspw.aasm.model.CodigoQREvento;
import tspw.aasm.model.Usuario;
import tspw.aasm.model.Evento;
import tspw.aasm.model.Inscripcion;

public interface ICodigoQRService {
    List<CodigoQR> buscarTodosCodigos();
    List<Evento> buscarEventosConResumen();
    Evento buscarEventoPorId(int idEvento);
    List<CodigoQR> buscarCodigosPorEvento(int idEvento);
    List<CodigoQR> buscarCodigosPorUsuario(int idUsuario);
    CodigoQR buscarCodigoPorAsistencia(int idAsistencia);
    void actualizarImagenesPorEvento(int idEvento, String urlActual);
    void actualizarImagenesPorUsuario(int idUsuario, String urlActual);
    void regenerarPorEvento(int idEvento, String urlActual);
    void generarParaInscripcion(Inscripcion inscripcion);
    void invalidarPorInscripcion(Inscripcion inscripcion);
    void invalidarPorEvento(int idEvento);
    String validarCodigo(String codigo);
    CodigoQREvento obtenerOCrearCodigoEvento(int idEvento);
    String registrarAsistenciaConCodigoEvento(String codigo, Usuario usuario);
}
