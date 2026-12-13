package tspw.aasm.Repository;


import org.springframework.data.jpa.repository.JpaRepository;

import tspw.aasm.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

}