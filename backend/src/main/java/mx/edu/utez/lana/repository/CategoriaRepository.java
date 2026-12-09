package mx.edu.utez.lana.repository;

import mx.edu.utez.lana.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    List<Categoria> findAllByOrderByTipoAscNombreAsc();
    boolean existsByNombreIgnoreCase(String nombre);
}