package mx.edu.utez.lana.repository;

import mx.edu.utez.lana.model.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {
    List<Movimiento> findByUsuarioIdAndFechaBetweenOrderByFechaDescIdDesc(Long usuarioId, LocalDate desde, LocalDate hasta);
    Optional<Movimiento> findByIdAndUsuarioId(Long id, Long usuarioId);
    boolean existsByCategoriaId(Long categoriaId);
    boolean existsByUsuarioId(Long usuarioId);
}