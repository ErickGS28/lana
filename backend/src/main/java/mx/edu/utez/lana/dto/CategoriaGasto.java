package mx.edu.utez.lana.dto;

import mx.edu.utez.lana.model.Categoria;
import mx.edu.utez.lana.model.NivelPresupuesto;

import java.math.BigDecimal;

/**
 * Gasto de una categoría en el mes.
 * porcentaje: parte del gasto total del mes. usoPresupuesto: porcentaje del límite consumido (null si no hay límite).
 */
public record CategoriaGasto(
        Categoria categoria,
        BigDecimal total,
        double porcentaje,
        BigDecimal limite,
        Double usoPresupuesto,
        NivelPresupuesto nivel) {
}