package mx.edu.utez.lana.dto;

import mx.edu.utez.lana.model.Rol;

/** Respuesta del login: el token y los datos básicos para pintar la interfaz. */
public record AuthRespuesta(String token, String nombre, String email, Rol rol) {
}