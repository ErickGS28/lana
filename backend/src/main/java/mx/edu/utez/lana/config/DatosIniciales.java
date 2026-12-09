package mx.edu.utez.lana.config;

import mx.edu.utez.lana.model.Categoria;
import mx.edu.utez.lana.model.Rol;
import mx.edu.utez.lana.model.TipoMovimiento;
import mx.edu.utez.lana.model.Usuario;
import mx.edu.utez.lana.repository.CategoriaRepository;
import mx.edu.utez.lana.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Datos mínimos para que la app funcione desde cero:
 * las categorías base y el primer SuperAdmin (credenciales por variables de entorno).
 * Solo inserta si las tablas están vacías.
 */
@Component
@Order(1)
public class DatosIniciales implements CommandLineRunner {

    private final CategoriaRepository categorias;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;

    public DatosIniciales(CategoriaRepository categorias, UsuarioRepository usuarios, PasswordEncoder encoder,
                          @Value("${app.admin.email}") String adminEmail,
                          @Value("${app.admin.password}") String adminPassword) {
        this.categorias = categorias;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (categorias.count() == 0) {
            categoria("Comida", TipoMovimiento.GASTO, "#F2B705");
            categoria("Transporte", TipoMovimiento.GASTO, "#4DA8DA");
            categoria("Vivienda", TipoMovimiento.GASTO, "#E07A5F");
            categoria("Servicios", TipoMovimiento.GASTO, "#9B8CF0");
            categoria("Salud", TipoMovimiento.GASTO, "#5FD0B0");
            categoria("Entretenimiento", TipoMovimiento.GASTO, "#F06BA8");
            categoria("Educación", TipoMovimiento.GASTO, "#8FC96A");
            categoria("Compras", TipoMovimiento.GASTO, "#FF9F43");
            categoria("Otros gastos", TipoMovimiento.GASTO, "#A8A08A");
            categoria("Salario", TipoMovimiento.INGRESO, "#6FCF97");
            categoria("Extra", TipoMovimiento.INGRESO, "#56C2A0");
        }
        if (!usuarios.existsByEmailIgnoreCase(adminEmail)) {
            Usuario admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setEmail(adminEmail.toLowerCase());
            admin.setPassword(encoder.encode(adminPassword));
            admin.setRol(Rol.SUPERADMIN);
            usuarios.save(admin);
        }
    }

    private void categoria(String nombre, TipoMovimiento tipo, String color) {
        categorias.save(new Categoria(nombre, tipo, color));
    }
}