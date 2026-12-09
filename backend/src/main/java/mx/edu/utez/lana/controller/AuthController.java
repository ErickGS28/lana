package mx.edu.utez.lana.controller;

import jakarta.validation.Valid;
import mx.edu.utez.lana.dto.AuthRespuesta;
import mx.edu.utez.lana.dto.LoginRequest;
import mx.edu.utez.lana.dto.RegistroRequest;
import mx.edu.utez.lana.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Rutas públicas: iniciar sesión y crear una cuenta. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) { this.service = service; }

    @PostMapping("/login")
    public AuthRespuesta login(@Valid @RequestBody LoginRequest req) { return service.login(req); }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthRespuesta registro(@Valid @RequestBody RegistroRequest req) { return service.registrar(req); }
}