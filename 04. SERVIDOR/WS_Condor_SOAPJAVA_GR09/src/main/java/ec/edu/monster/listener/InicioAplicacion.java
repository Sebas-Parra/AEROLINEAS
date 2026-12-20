package ec.edu.monster.listener;

import ec.edu.monster.dao.VuelosRepository;
import ec.edu.monster.db.AccesoDB;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Al desplegar el WAR programa los vuelos de los próximos 60 días para que siempre haya vuelos futuros. */
@WebListener
public class InicioAplicacion implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(InicioAplicacion.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent evento) {
        try {
            LOG.info(() -> "Aerolíneas Cóndor usa la base " + AccesoDB.descripcion());
            new VuelosRepository().programarVuelos();
            LOG.info("Vuelos de los próximos 60 días programados.");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "No se pudo usar la base de datos: " + e.getMessage()
                    + " Revisa .env.aws, el grupo de seguridad de RDS y que hayas ejecutado Inicializar-BaseAws.ps1.", e);
        }
    }
}
