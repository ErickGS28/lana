package mx.edu.utez.lana.dto;

import jakarta.validation.constraints.*;
import mx.edu.utez.lana.model.TipoMovimiento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Datos para registrar un movimiento. El dueño sale del token, no del cuerpo. */
public record MovimientoRequest(
        @NotBlank @Size(max = 100) String concepto,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal monto,
        @NotNull TipoMovimiento tipo,
        @NotNull Long categoriaId,
        @NotNull LocalDate fecha) {
}