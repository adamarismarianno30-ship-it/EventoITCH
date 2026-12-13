package tspw.aasm.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tspw.aasm.model.SolicitudPerfil;

public interface SolicitudPerfilRepository
        extends JpaRepository<SolicitudPerfil, Integer> {

    List<SolicitudPerfil> findByUsuario_IdUsuarioOrderByFechaSolicitudDesc(
            Integer idUsuario);

    List<SolicitudPerfil> findByEstadoOrderByFechaSolicitudDesc(
            SolicitudPerfil.EstadoSolicitud estado);
}