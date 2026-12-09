package mx.edu.utez.lana.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/** Catálogo de categorías. Lo administra el SuperAdmin; los usuarios solo lo consultan. */
@Entity
@Table(name = "categorias")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String nombre;

    /** GASTO o INGRESO. No cambia una vez creada. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimiento tipo;

    /** Color en hexadecimal, por ejemplo #F2B705. */
    @Column(nullable = false, length = 7)
    private String color;

    protected Categoria() {}

    public Categoria(String nombre, TipoMovimiento tipo, String color) {
        this.nombre = nombre;
        this.tipo = tipo;
        this.color = color;
    }

    @JsonIgnore
    public boolean esGasto() { return tipo == TipoMovimiento.GASTO; }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public TipoMovimiento getTipo() { return tipo; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
}
