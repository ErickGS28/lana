package mx.edu.utez.lana.service;

import mx.edu.utez.lana.dto.CategoriaRequest;
import mx.edu.utez.lana.model.Categoria;
import mx.edu.utez.lana.repository.CategoriaRepository;
import mx.edu.utez.lana.repository.MovimientoRepository;
import mx.edu.utez.lana.repository.PresupuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** CRUD del catálogo de categorías (uso exclusivo del SuperAdmin, salvo listar). */
@Service
@Transactional
public class CategoriaService {

    private final CategoriaRepository repo;
    private final MovimientoRepository movimientos;
    private final PresupuestoRepository presupuestos;

    public CategoriaService(CategoriaRepository repo, MovimientoRepository movimientos,
                            PresupuestoRepository presupuestos) {
        this.repo = repo;
        this.movimientos = movimientos;
        this.presupuestos = presupuestos;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() { return repo.findAllByOrderByTipoAscNombreAsc(); }

    public Categoria crear(CategoriaRequest req) {
        if (req.tipo() == null) throw new ReglaNegocioException("El tipo es obligatorio (GASTO o INGRESO)");
        String nombre = req.nombre().trim();
        if (repo.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe una categoría llamada " + nombre);
        }
        return repo.save(new Categoria(nombre, req.tipo(), req.color()));
    }

    public Categoria actualizar(Long id, CategoriaRequest req) {
        Categoria c = buscar(id);
        String nombre = req.nombre().trim();
        if (!c.getNombre().equalsIgnoreCase(nombre) && repo.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe una categoría llamada " + nombre);
        }
        c.setNombre(nombre);
        c.setColor(req.color());
        return repo.save(c);
    }

    public void eliminar(Long id) {
        Categoria c = buscar(id);
        if (movimientos.existsByCategoriaId(id) || presupuestos.existsByCategoriaId(id)) {
            throw new ReglaNegocioException("No se puede eliminar: la categoría ya tiene movimientos o presupuestos");
        }
        repo.delete(c);
    }

    private Categoria buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new NoEncontradoException("Categoría " + id + " no encontrada"));
    }
}