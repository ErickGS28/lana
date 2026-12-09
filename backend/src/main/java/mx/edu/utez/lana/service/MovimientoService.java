package mx.edu.utez.lana.service;

import mx.edu.utez.lana.dto.MovimientoRequest;
import mx.edu.utez.lana.model.Categoria;
import mx.edu.utez.lana.model.Movimiento;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.repository.CategoriaRepository;
import mx.edu.utez.lana.repository.MovimientoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

/** Movimientos del usuario autenticado. Nunca se tocan los de otra persona. */
@Service
@Transactional
public class MovimientoService {

    private final MovimientoRepository repo;
    private final CategoriaRepository categorias;

    public MovimientoService(MovimientoRepository repo, CategoriaRepository categorias) {
        this.repo = repo;
        this.categorias = categorias;
    }

    @Transactional(readOnly = true)
    public List<Movimiento> listar(Usuario usuario, YearMonth mes, Long categoriaId) {
        List<Movimiento> delMes = repo.findByUsuarioIdAndFechaBetweenOrderByFechaDescIdDesc(
                usuario.getId(), mes.atDay(1), mes.atEndOfMonth());
        if (categoriaId == null) return delMes;
        return delMes.stream().filter(m -> m.getCategoria().getId().equals(categoriaId)).toList();
    }

    public Movimiento crear(Usuario usuario, MovimientoRequest req) {
        Categoria categoria = categorias.findById(req.categoriaId())
                .orElseThrow(() -> new NoEncontradoException("Categoría " + req.categoriaId() + " no encontrada"));
        if (categoria.getTipo() != req.tipo()) {
            throw new ReglaNegocioException(
                    "La categoría " + categoria.getNombre() + " no corresponde a un " + req.tipo());
        }
        Movimiento m = new Movimiento();
        m.setConcepto(req.concepto().trim());
        m.setMonto(req.monto());
        m.setTipo(req.tipo());
        m.setCategoria(categoria);
        m.setFecha(req.fecha());
        m.setUsuario(usuario);
        return repo.save(m);
    }

    public void eliminar(Usuario usuario, Long id) {
        // Si el movimiento existe pero es de otro usuario, se responde igual que si no existiera.
        Movimiento m = repo.findByIdAndUsuarioId(id, usuario.getId())
                .orElseThrow(() -> new NoEncontradoException("Movimiento " + id + " no encontrado"));
        repo.delete(m);
    }
}