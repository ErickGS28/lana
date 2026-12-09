package mx.edu.utez.lana.config;

import mx.edu.utez.lana.model.*;
import mx.edu.utez.lana.repository.CategoriaRepository;
import mx.edu.utez.lana.repository.MovimientoRepository;
import mx.edu.utez.lana.repository.PresupuestoRepository;
import mx.edu.utez.lana.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/** Crea el usuario demo@lana.com (clave Demo12345) con datos de ejemplo si SEED_DEMO=true y no existe. */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DatosDemo implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final MovimientoRepository movimientos;
    private final PresupuestoRepository presupuestos;
    private final PasswordEncoder encoder;

    public DatosDemo(UsuarioRepository usuarios, CategoriaRepository categorias, MovimientoRepository movimientos,
                     PresupuestoRepository presupuestos, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.movimientos = movimientos;
        this.presupuestos = presupuestos;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (usuarios.existsByEmailIgnoreCase("demo@lana.com")) return;

        Usuario demo = new Usuario();
        demo.setNombre("Usuario Demo");
        demo.setEmail("demo@lana.com");
        demo.setPassword(encoder.encode("Demo12345"));
        demo.setRol(Rol.USUARIO);
        usuarios.save(demo);

        YearMonth mes = YearMonth.now();
        YearMonth ant = mes.minusMonths(1);
        int hoy = Math.min(LocalDate.now().getDayOfMonth(), 28);

        add(demo, "Quincena", "9500", "Salario", mes, 1);
        add(demo, "Quincena", "9500", "Salario", mes, Math.min(15, hoy));
        add(demo, "Renta", "5200", "Vivienda", mes, 1);
        add(demo, "Súper", "1850", "Comida", mes, 3);
        add(demo, "Tacos con amigos", "320", "Comida", mes, Math.min(8, hoy));
        add(demo, "Comida del trabajo", "1450", "Comida", mes, Math.min(12, hoy));
        add(demo, "Gasolina", "900", "Transporte", mes, 5);
        add(demo, "Uber", "260", "Transporte", mes, Math.min(10, hoy));
        add(demo, "Internet", "599", "Servicios", mes, 2);
        add(demo, "Luz", "430", "Servicios", mes, 6);
        add(demo, "Cine y palomitas", "380", "Entretenimiento", mes, Math.min(9, hoy));
        add(demo, "Spotify", "129", "Entretenimiento", mes, 4);
        add(demo, "Tenis", "1790", "Compras", mes, Math.min(11, hoy));
        add(demo, "Farmacia", "240", "Salud", mes, 7);

        add(demo, "Quincena", "9500", "Salario", ant, 1);
        add(demo, "Quincena", "9500", "Salario", ant, 15);
        add(demo, "Renta", "5200", "Vivienda", ant, 1);
        add(demo, "Súper", "2300", "Comida", ant, 4);
        add(demo, "Gasolina", "1100", "Transporte", ant, 6);
        add(demo, "Servicios", "1050", "Servicios", ant, 8);
        add(demo, "Salidas", "900", "Entretenimiento", ant, 14);

        limite(demo, "Comida", "3000");
        limite(demo, "Transporte", "2000");
        limite(demo, "Entretenimiento", "500");
        limite(demo, "Compras", "1500");
        limite(demo, "Servicios", "1200");
    }

    private Categoria cat(String nombre) {
        return categorias.findAll().stream().filter(c -> c.getNombre().equalsIgnoreCase(nombre)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Falta la categoría " + nombre));
    }

    private void add(Usuario u, String concepto, String monto, String categoria, YearMonth mes, int dia) {
        Categoria c = cat(categoria);
        Movimiento m = new Movimiento();
        m.setConcepto(concepto);
        m.setMonto(new BigDecimal(monto));
        m.setTipo(c.getTipo());
        m.setCategoria(c);
        m.setFecha(mes.atDay(dia));
        m.setUsuario(u);
        movimientos.save(m);
    }

    private void limite(Usuario u, String categoria, String limite) {
        presupuestos.save(new Presupuesto(u, cat(categoria), new BigDecimal(limite)));
    }
}