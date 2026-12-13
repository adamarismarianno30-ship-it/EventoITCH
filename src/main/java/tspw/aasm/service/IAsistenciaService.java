package tspw.aasm.service;
import java.util.List;
import tspw.aasm.model.Asistencia;
import tspw.aasm.model.Inscripcion;
import tspw.aasm.model.Usuario;

public interface IAsistenciaService {
    List<Asistencia> buscarTodasAsistencias();
    List<Asistencia> buscarAsistenciasPorUsuario(int idUsuario);
    void crearRegistrosDeInscripcion(Inscripcion inscripcion);
    void editarAsistencia(int idAsistencia, boolean asistio, String username);
    List<Usuario> buscarEstudiantes(String texto);

    Usuario buscarEstudiantePorId(int idUsuario);
}
