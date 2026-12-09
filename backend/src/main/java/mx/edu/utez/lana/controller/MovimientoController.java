package mx.edu.utez.lana.controller;

import jakarta.validation.Valid;
import mx.edu.utez.lana.dto.MovimientoRequest;
import mx.edu.utez.lana.model.Movimiento;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.service.MovimientoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/movimientos")
public class MovimientoController {

    private final MovimientoService service;

    public MovimientoController(MovimientoService service) { this.service = service; }

    @GetMapping
    public List<Movimiento> listar(
            @AuthenticationPrincipal Usuario usuario,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes,
            @RequestParam(required = false) Long categoria) {
        return service.listar(usuario, mes != null ? mes : YearMonth.now(), categoria);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Movimiento crear(@AuthenticationPrincipal Usuario usuario, @Valid @RequestBody MovimientoRequest req) {
        return service.crear(usuario, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id) {
        service.eliminar(usuario, id);
    }
}