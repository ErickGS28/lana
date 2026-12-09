package mx.edu.utez.lana.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.edu.utez.lana.model.Rol;

/** Alta o edición de usuarios por el SuperAdmin. Al editar, password vacío = no se cambia. */
public record UsuarioRequest(
        @NotBlank @Size(max = 80) String nombre,
        @NotBlank @Email @Size(max = 120) String email,
        @Size(max = 72) String password,
        @NotNull Rol rol,
        boolean activo) {
}