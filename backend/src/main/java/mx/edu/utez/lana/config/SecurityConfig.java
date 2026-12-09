package mx.edu.utez.lana.config;

import mx.edu.utez.lana.repository.UsuarioRepository;
import mx.edu.utez.lana.security.JwtFilter;
import mx.edu.utez.lana.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/** Reglas de seguridad: API sin sesión (stateless), autenticada con JWT y protegida por rol. */
@Configuration
public class SecurityConfig {

    @Value("${app.cors.allowed-origins}")
    private String[] origenes;

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, JwtService jwt, UsuarioRepository usuarios) throws Exception {
        http
            .csrf(c -> c.disable()) // no hay cookies de sesión, el token va en el header
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/**", "/actuator/health").permitAll()
                .requestMatchers("/api/admin/**").hasRole("SUPERADMIN")
                // Las categorías las puede leer cualquier usuario autenticado, pero solo el SuperAdmin las modifica.
                .requestMatchers(HttpMethod.GET, "/api/categorias").authenticated()
                .requestMatchers("/api/categorias/**").hasRole("SUPERADMIN")
                // Las finanzas personales son solo para el rol USUARIO.
                .requestMatchers("/api/movimientos/**", "/api/presupuestos/**", "/api/resumen/**").hasRole("USUARIO")
                .anyRequest().denyAll())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> json(res, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión"))
                .accessDeniedHandler((req, res, ex) -> json(res, HttpStatus.FORBIDDEN, "No tienes permiso para esta acción")))
            .addFilterBefore(new JwtFilter(jwt, usuarios), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(origenes));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", c);
        return fuente;
    }

    private static void json(jakarta.servlet.http.HttpServletResponse res, HttpStatus estado, String mensaje)
            throws java.io.IOException {
        res.setStatus(estado.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }
}