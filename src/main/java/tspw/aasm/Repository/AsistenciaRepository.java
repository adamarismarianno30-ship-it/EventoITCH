package tspw.aasm.Repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tspw.aasm.dto.ReporteAsistenciaDTO;
import tspw.aasm.model.Asistencia;
import tspw.aasm.model.Usuario;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Integer> {

    // El reporte se obtiene con JPQL/JPA; cuenta estudiantes distintos por evento.
    @Query("SELECT new tspw.aasm.dto.ReporteAsistenciaDTO(a.evento.idEvento, a.evento.titulo, "
            + "COUNT(DISTINCT a.usuario.idUsuario)) "
            + "FROM Asistencia a WHERE a.asistio = true "
            + "AND a.usuario.tipoUsuario = :tipoUsuario "
            + "AND a.fechaEvento BETWEEN :desde AND :hasta "
            + "AND (:idEvento IS NULL OR a.evento.idEvento = :idEvento) "
            + "GROUP BY a.evento.idEvento, a.evento.titulo "
            + "ORDER BY a.evento.titulo")
    List<ReporteAsistenciaDTO> generarReporteEstudiantes(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("idEvento") Integer idEvento,
            @Param("tipoUsuario") Usuario.TipoUsuario tipoUsuario);
}
