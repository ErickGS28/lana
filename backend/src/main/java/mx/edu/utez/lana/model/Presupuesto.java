package mx.edu.utez.lana.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

/** Límite mensual de gasto que un usuario fija para una categoría. */
@Entity
@Table(name = "presupuestos", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "categoria_id"}))
public class Presupuesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Usuario usuario;

    @ManyToOne(optional = false)
    private Categoria categoria;

    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal limite;

    protected Presupuesto() {}

    public Presupuesto(Usuario usuario, Categoria categoria, BigDecimal limite) {
        this.usuario = usuario;
        this.categoria = categoria;
        this.limite = limite;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Categoria getCategoria() { return categoria; }
    public BigDecimal getLimite() { return limite; }
    public void setLimite(BigDecimal limite) { this.limite = limite; }
}
