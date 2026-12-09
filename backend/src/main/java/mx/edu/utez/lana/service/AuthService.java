package mx.edu.utez.lana.service;

import mx.edu.utez.lana.dto.AuthRespuesta;
import mx.edu.utez.lana.dto.LoginRequest;
import mx.edu.utez.lana.dto.RegistroRequest;
import mx.edu.utez.lana.model.Rol;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.repository.UsuarioRepository;
import mx.edu.utez.lana.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Inicio de sesión y registro de cuentas nuevas. */
@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthRespuesta login(LoginRequest req) {
        Usuario u = usuarios.findByEmailIgnoreCase(req.email().trim())
                .filter(Usuario::isActivo)
                .filter(x -> encoder.matches(req.password(), x.getPassword()))
                .orElseThrow(CredencialesInvalidasException::new); // mismo error si falla el correo o la clave
        return respuesta(u);
    }

    /** El registro público siempre crea usuarios con rol USUARIO. */
    public AuthRespuesta registrar(RegistroRequest req) {
        String email = req.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) throw new ReglaNegocioException("Ese correo ya está registrado");
        Usuario u = new Usuario();
        u.setNombre(req.nombre().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(req.password()));
        u.setRol(Rol.USUARIO);
        return respuesta(usuarios.save(u));
    }

    private AuthRespuesta respuesta(Usuario u) {
        return new AuthRespuesta(jwt.generar(u), u.getNombre(), u.getEmail(), u.getRol());
    }
}