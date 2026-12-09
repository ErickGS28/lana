package mx.edu.utez.lana.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import mx.edu.utez.lana.model.TipoMovimiento;

/** Alta o edición de una categoría. Al editar, el tipo se ignora (no se puede cambiar). */
public record CategoriaRequest(
        @NotBlank @Size(max = 40) String nombre,
        TipoMovimiento tipo,
        @NotBlank @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "debe ser un color como #F2B705") String color) {
}