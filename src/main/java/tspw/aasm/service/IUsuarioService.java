package tspw.aasm.service;
import java.util.List;
import tspw.aasm.model.Usuario;
public interface IUsuarioService {
    List<Usuario> buscarUsuariosActivos();
    List<Usuario> buscarPersonasPorLike(String texto);
    Usuario buscarUsuarioPorId(int idUsuario);
    Usuario buscarUsuarioPorUsername(String username);
}
