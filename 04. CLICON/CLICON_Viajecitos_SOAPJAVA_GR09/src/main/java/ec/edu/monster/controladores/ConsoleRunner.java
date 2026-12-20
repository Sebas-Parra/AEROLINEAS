package ec.edu.monster.controladores;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Arranca el menú de consola cuando Spring Boot termina de iniciar. */
@Component
public class ConsoleRunner implements CommandLineRunner {

    @Override
    public void run(String... args) {
        new ConsolaController().iniciar();
    }
}
