package ec.edu.monster.service;

/** La sesión no existe o venció. Viaja al cliente como SOAP Fault; el mensaje empieza con «Sesión no válida». */
public class SesionInvalidaException extends RuntimeException {

    public SesionInvalidaException() {
        super("Sesión no válida o vencida. Inicia sesión otra vez.");
    }
}
