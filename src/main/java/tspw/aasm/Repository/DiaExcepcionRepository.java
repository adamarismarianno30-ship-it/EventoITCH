package tspw.aasm.Repository;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tspw.aasm.model.DiaExcepcion;

public interface DiaExcepcionRepository extends JpaRepository<DiaExcepcion, Integer> {
    Optional<DiaExcepcion> findByFecha(LocalDate fecha);
}
