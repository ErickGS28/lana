package mx.edu.utez.lana.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para que una persona cree su propia cuenta (siempre con rol USUARIO). */
public record RegistroRequest(
        @NotBlank @Size(max = 80) String nombre,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres") String password) {
}