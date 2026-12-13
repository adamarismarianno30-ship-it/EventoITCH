package tspw.aasm.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tspw.aasm.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByUsername(String username);
    Optional<Usuario> findByEmail(String email);

    @Query("SELECT u FROM Usuario u WHERE u.tipoUsuario IN :tipos "
            + "AND u.estado = 1 AND (:texto = '' OR "
            + "LOWER(u.nombre) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
            + "LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
            + "LOWER(CONCAT(u.nombre, ' ', u.apellidos)) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
            + "LOWER(u.numeroControlRFC) LIKE LOWER(CONCAT('%', :texto, '%'))) "
            + "ORDER BY u.apellidos, u.nombre")
    List<Usuario> buscarPersonasPorLike(@Param("texto") String texto,
            @Param("tipos") List<Usuario.TipoUsuario> tipos);
}
