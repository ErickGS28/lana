package mx.edu.utez.lana.service;

import mx.edu.utez.lana.dto.UsuarioRequest;
import mx.edu.utez.lana.model.Rol;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.repository.MovimientoRepository;
import mx.edu.utez.lana.repository.PresupuestoRepository;
import mx.edu.utez.lana.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** CRUD de usuarios (uso exclusivo del SuperAdmin). */
@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository repo;
    private final MovimientoRepository movimientos;
    private final PresupuestoRepository presupuestos;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repo, MovimientoRepository movimientos,
                          PresupuestoRepository presupuestos, PasswordEncoder encoder) {
        this.repo = repo;
        this.movimientos = movimientos;
        this.presupuestos = presupuestos;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() { return repo.findAll(); }

    public Usuario crear(UsuarioRequest req) {
        validarPassword(req.password(), true);
        String email = req.email().trim().toLowerCase();
        if (repo.existsByEmailIgnoreCase(email)) throw new ReglaNegocioException("Ese correo ya está registrado");
        Usuario u = new Usuario();
        u.setNombre(req.nombre().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(req.password()));
        u.setRol(req.rol());
        u.setActivo(req.activo());
        return repo.save(u);
    }

    public Usuario actualizar(Usuario actual, Long id, UsuarioRequest req) {
        Usuario u = buscar(id);
        String email = req.email().trim().toLowerCase();
        repo.findByEmailIgnoreCase(email).filter(otro -> !otro.getId().equals(id)).ifPresent(otro -> {
            throw new ReglaNegocioException("Ese correo ya está registrado");
        });
        // El SuperAdmin no puede quitarse a sí mismo el rol ni desactivarse (se quedaría sin acceso).
        if (actual.getId().equals(id) && (req.rol() != Rol.SUPERADMIN || !req.activo())) {
            throw new ReglaNegocioException("No puedes cambiar tu propio rol ni desactivarte");
        }
        u.setNombre(req.nombre().trim());
        u.setEmail(email);
        u.setRol(req.rol());
        u.setActivo(req.activo());
        if (req.password() != null && !req.password().isBlank()) {
            validarPassword(req.password(), false);
            u.setPassword(encoder.encode(req.password()));
        }
        return repo.save(u);
    }

    public void eliminar(Usuario actual, Long id) {
        Usuario u = buscar(id);
        if (actual.getId().equals(id)) throw new ReglaNegocioException("No puedes eliminar tu propio usuario");
        if (movimientos.existsByUsuarioId(id)) {
            throw new ReglaNegocioException("El usuario ya tiene movimientos; mejor desactívalo");
        }
        presupuestos.deleteByUsuarioId(id);
        repo.delete(u);
    }

    private Usuario buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new NoEncontradoException("Usuario " + id + " no encontrado"));
    }

    private static void validarPassword(String password, boolean obligatoria) {
        if (password == null || password.isBlank()) {
            if (obligatoria) throw new ReglaNegocioException("La contraseña es obligatoria");
            return;
        }
        if (password.length() < 8) throw new ReglaNegocioException("La contraseña debe tener al menos 8 caracteres");
    }
}