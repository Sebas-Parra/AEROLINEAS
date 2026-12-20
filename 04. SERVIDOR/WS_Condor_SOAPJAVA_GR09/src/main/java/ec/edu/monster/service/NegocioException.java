package ec.edu.monster.service;

/** Regla de negocio incumplida: su mensaje se puede mostrar al usuario. */
public class NegocioException extends RuntimeException {

    public NegocioException(String mensaje) {
        super(mensaje);
    }
}
