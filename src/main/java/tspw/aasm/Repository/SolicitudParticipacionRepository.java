package tspw.aasm.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tspw.aasm.model.SolicitudParticipacion;

public interface SolicitudParticipacionRepository extends JpaRepository<SolicitudParticipacion, Integer> {
}
