package mx.edu.utez.lana.repository;

import mx.edu.utez.lana.model.Presupuesto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PresupuestoRepository extends JpaRepository<Presupuesto, Long> {
    List<Presupuesto> findByUsuarioId(Long usuarioId);
    Optional<Presupuesto> findByUsuarioIdAndCategoriaId(Long usuarioId, Long categoriaId);
    boolean existsByCategoriaId(Long categoriaId);
    void deleteByUsuarioIdAndCategoriaId(Long usuarioId, Long categoriaId);
    void deleteByUsuarioId(Long usuarioId);
}