package tspw.aasm.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tspw.aasm.model.Agenda;

public interface AgendaRepository extends JpaRepository<Agenda, Integer> {

}
