package tspw.aasm.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tspw.aasm.model.ReporteGenerado;

public interface ReporteGeneradoRepository extends JpaRepository<ReporteGenerado, Integer> {
    List<ReporteGenerado> findTop20ByOrderByFechaGeneracionDesc();
}
