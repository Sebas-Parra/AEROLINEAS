package ec.edu.monster.servicios;

/** Error que el cliente muestra tal cual. sesionVencida indica que hay que volver a iniciar sesión. */
public class CondorException extends RuntimeException {

    private final boolean sesionVencida;

    public CondorException(String mensaje, boolean sesionVencida) {
        super(mensaje);
        this.sesionVencida = sesionVencida;
    }

    public boolean isSesionVencida() {
        return sesionVencida;
    }
}
