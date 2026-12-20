package ec.edu.monster.ws;

import ec.edu.monster.service.NegocioException;
import ec.edu.monster.service.SesionInvalidaException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Traduce las fallas a SOAP Fault: las de negocio con su mensaje, las técnicas con uno genérico y registro en el log. */
final class Errores {

    private static final Logger LOG = Logger.getLogger("ec.edu.monster.ws");

    @FunctionalInterface
    interface Operacion<T> {
        T ejecutar() throws SQLException;
    }

    private Errores() {
    }

    static <T> T soap(String nombre, Operacion<T> operacion) {
        try {
            return operacion.ejecutar();
        } catch (NegocioException | SesionInvalidaException e) {
            throw e;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error de base de datos en " + nombre, e);
            throw new IllegalStateException("No se pudo usar la base de datos de Aerolíneas Cóndor. Inténtalo de nuevo.");
        } catch (IllegalStateException e) {
            LOG.log(Level.SEVERE, "Configuración incompleta en " + nombre, e);
            throw e;
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Error inesperado en " + nombre, e);
            throw new IllegalStateException("Error interno del servidor de Aerolíneas Cóndor.");
        }
    }
}
