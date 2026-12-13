package tspw.aasm.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tspw.aasm.model.Espacio;

public interface EspacioRepository extends JpaRepository<Espacio, Integer> {

}
