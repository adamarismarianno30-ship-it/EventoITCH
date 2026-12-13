package tspw.aasm.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tspw.aasm.model.Clima;

public interface ClimaRepository extends JpaRepository<Clima, Integer> {
}
