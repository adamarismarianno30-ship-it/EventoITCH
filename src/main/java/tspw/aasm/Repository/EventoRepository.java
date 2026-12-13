package tspw.aasm.Repository;


import org.springframework.data.jpa.repository.JpaRepository;

import tspw.aasm.model.Evento;

public interface EventoRepository extends JpaRepository<Evento, Integer> {

}