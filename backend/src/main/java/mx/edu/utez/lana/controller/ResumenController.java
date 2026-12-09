package mx.edu.utez.lana.controller;

import mx.edu.utez.lana.dto.ResumenMes;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.service.ResumenService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/resumen")
public class ResumenController {

    private final ResumenService service;

    public ResumenController(ResumenService service) { this.service = service; }

    @GetMapping
    public ResumenMes resumen(@AuthenticationPrincipal Usuario usuario,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes) {
        return service.resumen(usuario, mes != null ? mes : YearMonth.now());
    }
}