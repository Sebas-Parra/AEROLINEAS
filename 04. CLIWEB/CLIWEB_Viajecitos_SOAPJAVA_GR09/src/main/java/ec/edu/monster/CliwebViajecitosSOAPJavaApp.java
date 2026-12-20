package ec.edu.monster;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Viajecitos SA: sistema web que compra boletos a Aerolíneas Cóndor por SOAP. Abre http://localhost:8081 */
@SpringBootApplication
public class CliwebViajecitosSOAPJavaApp {

    public static void main(String[] args) {
        SpringApplication.run(CliwebViajecitosSOAPJavaApp.class, args);
    }
}
