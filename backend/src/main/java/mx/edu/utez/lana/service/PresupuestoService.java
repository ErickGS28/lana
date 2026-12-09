package mx.edu.utez.lana.service;

import mx.edu.utez.lana.model.Categoria;
import mx.edu.utez.lana.model.Presupuesto;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.repository.CategoriaRepository;
import mx.edu.utez.lana.repository.PresupuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Límites mensuales por categoría de cada usuario. */
@Service
@Transactional
public class PresupuestoService {

    private final PresupuestoRepository repo;
    private final CategoriaRepository categorias;

    public PresupuestoService(PresupuestoRepository repo, CategoriaRepository categorias) {
        this.repo = repo;
        this.categorias = categorias;
    }

    @Transactional(readOnly = true)
    public List<Presupuesto> listar(Usuario usuario) { return repo.findByUsuarioId(usuario.getId()); }

    public Presupuesto fijar(Usuario usuario, Long categoriaId, BigDecimal limite) {
        Categoria categoria = categorias.findById(categoriaId)
                .orElseThrow(() -> new NoEncontradoException("Categoría " + categoriaId + " no encontrada"));
        if (!categoria.esGasto()) {
            throw new ReglaNegocioException("Solo se puede fijar presupuesto a categorías de gasto");
        }
        if (limite == null || limite.signum() <= 0) {
            throw new ReglaNegocioException("El límite debe ser mayor a cero");
        }
        Presupuesto p = repo.findByUsuarioIdAndCategoriaId(usuario.getId(), categoriaId)
                .orElse(new Presupuesto(usuario, categoria, limite));
        p.setLimite(limite);
        return repo.save(p);
    }

    public void quitar(Usuario usuario, Long categoriaId) {
        repo.deleteByUsuarioIdAndCategoriaId(usuario.getId(), categoriaId);
    }
}