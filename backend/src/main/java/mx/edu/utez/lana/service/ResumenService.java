package mx.edu.utez.lana.service;

import mx.edu.utez.lana.dto.CategoriaGasto;
import mx.edu.utez.lana.dto.ResumenMes;
import mx.edu.utez.lana.model.*;
import mx.edu.utez.lana.repository.CategoriaRepository;
import mx.edu.utez.lana.repository.MovimientoRepository;
import mx.edu.utez.lana.repository.PresupuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ResumenService {

    /** A partir de este porcentaje del límite se avisa que el presupuesto está cerca de agotarse. */
    static final double UMBRAL_CERCA = 80.0;

    private final MovimientoRepository movimientos;
    private final PresupuestoRepository presupuestos;
    private final CategoriaRepository categorias;

    public ResumenService(MovimientoRepository movimientos, PresupuestoRepository presupuestos,
                          CategoriaRepository categorias) {
        this.movimientos = movimientos;
        this.presupuestos = presupuestos;
        this.categorias = categorias;
    }

    public ResumenMes resumen(Usuario usuario, YearMonth mes) {
        Long uid = usuario.getId();
        List<Movimiento> delMes = movimientos.findByUsuarioIdAndFechaBetweenOrderByFechaDescIdDesc(
                uid, mes.atDay(1), mes.atEndOfMonth());
        YearMonth anterior = mes.minusMonths(1);
        List<Movimiento> delAnterior = movimientos.findByUsuarioIdAndFechaBetweenOrderByFechaDescIdDesc(
                uid, anterior.atDay(1), anterior.atEndOfMonth());

        BigDecimal ingresos = sumar(delMes, TipoMovimiento.INGRESO);
        BigDecimal gastos = sumar(delMes, TipoMovimiento.GASTO);

        Map<Long, BigDecimal> limites = new HashMap<>();
        presupuestos.findByUsuarioId(uid).forEach(p -> limites.put(p.getCategoria().getId(), p.getLimite()));

        List<CategoriaGasto> lista = new ArrayList<>();
        for (Categoria c : categorias.findAllByOrderByTipoAscNombreAsc()) {
            if (!c.esGasto()) continue;
            BigDecimal total = delMes.stream()
                    .filter(m -> m.getTipo() == TipoMovimiento.GASTO && m.getCategoria().getId().equals(c.getId()))
                    .map(Movimiento::getMonto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            lista.add(construir(c, total, gastos, limites.get(c.getId())));
        }
        lista.sort(Comparator.comparing(CategoriaGasto::total).reversed());

        return new ResumenMes(mes.toString(), ingresos, gastos, ingresos.subtract(gastos),
                sumar(delAnterior, TipoMovimiento.GASTO), lista);
    }

    static CategoriaGasto construir(Categoria c, BigDecimal total, BigDecimal gastoTotal, BigDecimal limite) {
        double porcentaje = gastoTotal.signum() == 0 ? 0
                : total.multiply(BigDecimal.valueOf(100)).divide(gastoTotal, 1, RoundingMode.HALF_UP).doubleValue();
        Double uso = null;
        NivelPresupuesto nivel = NivelPresupuesto.SIN_PRESUPUESTO;
        if (limite != null && limite.signum() > 0) {
            uso = total.multiply(BigDecimal.valueOf(100)).divide(limite, 1, RoundingMode.HALF_UP).doubleValue();
            nivel = nivelPara(uso);
        }
        return new CategoriaGasto(c, total, porcentaje, limite, uso, nivel);
    }

    static NivelPresupuesto nivelPara(double usoPorcentaje) {
        if (usoPorcentaje > 100) return NivelPresupuesto.EXCEDIDO;
        if (usoPorcentaje >= UMBRAL_CERCA) return NivelPresupuesto.CERCA;
        return NivelPresupuesto.OK;
    }

    private static BigDecimal sumar(List<Movimiento> lista, TipoMovimiento tipo) {
        return lista.stream().filter(m -> m.getTipo() == tipo)
                .map(Movimiento::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}