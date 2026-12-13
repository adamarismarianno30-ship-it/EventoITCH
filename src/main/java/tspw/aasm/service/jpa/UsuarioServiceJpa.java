package tspw.aasm.service.jpa;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import tspw.aasm.Repository.UsuarioRepository;
import tspw.aasm.model.Usuario;
import tspw.aasm.service.IUsuarioService;

@Service
@Primary
public class UsuarioServiceJpa implements IUsuarioService {
    @Autowired private UsuarioRepository repoUsuario;
    @Override public List<Usuario> buscarUsuariosActivos() {
        return repoUsuario.findAll().stream()
                .filter(u -> Integer.valueOf(1).equals(u.getEstado()))
                .sorted(Comparator.comparing(Usuario::getNombre, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .collect(Collectors.toList());
    }
    @Override public List<Usuario> buscarPersonasPorLike(String texto) {
        String filtro = texto == null ? "" : texto.trim();
        if (filtro.length() < 2) return List.of();
        return repoUsuario.buscarPersonasPorLike(filtro, List.of(
                Usuario.TipoUsuario.ESTUDIANTE,
                Usuario.TipoUsuario.DOCENTE,
                Usuario.TipoUsuario.INVITADO));
    }
    @Override public Usuario buscarUsuarioPorUsername(String username) {
        return repoUsuario.findByUsername(username).orElse(null);
    }
    @Override public Usuario buscarUsuarioPorId(int idUsuario) {
        Optional<Usuario> optional = repoUsuario.findById(idUsuario);
        if (optional.isPresent()) return optional.get();
        return null;
    }
}
