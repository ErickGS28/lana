package mx.edu.utez.lana.service;

/** Correo o contraseña incorrectos (o usuario inactivo). Se responde con 401. */
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException() { super("Correo o contraseña incorrectos"); }
}