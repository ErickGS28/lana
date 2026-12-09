package mx.edu.utez.lana.controller;

import jakarta.validation.Valid;
import mx.edu.utez.lana.dto.UsuarioRequest;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Administración de usuarios. Todo el controlador es solo para SuperAdmin (ver SecurityConfig). */
@RestController
@RequestMapping("/api/admin/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) { this.service = service; }

    @GetMapping
    public List<Usuario> listar() { return service.listar(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Usuario crear(@Valid @RequestBody UsuarioRequest req) { return service.crear(req); }

    @PutMapping("/{id}")
    public Usuario actualizar(@AuthenticationPrincipal Usuario actual, @PathVariable Long id,
                              @Valid @RequestBody UsuarioRequest req) {
        return service.actualizar(actual, id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@AuthenticationPrincipal Usuario actual, @PathVariable Long id) {
        service.eliminar(actual, id);
    }
}