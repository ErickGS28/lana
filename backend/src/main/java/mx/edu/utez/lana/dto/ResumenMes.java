package mx.edu.utez.lana.dto;

import java.math.BigDecimal;
import java.util.List;

public record ResumenMes(
        String mes,
        BigDecimal ingresos,
        BigDecimal gastos,
        BigDecimal balance,
        BigDecimal gastosMesAnterior,
        List<CategoriaGasto> categorias) {
}
