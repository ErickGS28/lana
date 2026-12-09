package mx.edu.utez.lana.controller;

import mx.edu.utez.lana.model.Presupuesto;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.service.PresupuestoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/presupuestos")
public class PresupuestoController {

    private final PresupuestoService service;

    public PresupuestoController(PresupuestoService service) { this.service = service; }

    @GetMapping
    public List<Presupuesto> listar(@AuthenticationPrincipal Usuario usuario) { return service.listar(usuario); }

    @PutMapping("/{categoriaId}")
    public Presupuesto fijar(@AuthenticationPrincipal Usuario usuario, @PathVariable Long categoriaId,
                             @RequestBody Map<String, BigDecimal> body) {
        return service.fijar(usuario, categoriaId, body.get("limite"));
    }

    @DeleteMapping("/{categoriaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitar(@AuthenticationPrincipal Usuario usuario, @PathVariable Long categoriaId) {
        service.quitar(usuario, categoriaId);
    }
}