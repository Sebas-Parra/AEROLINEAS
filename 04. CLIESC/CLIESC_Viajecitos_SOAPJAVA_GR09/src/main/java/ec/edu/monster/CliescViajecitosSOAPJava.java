package ec.edu.monster;

import ec.edu.monster.vista.Login;
import ec.edu.monster.vista.Ui;
import java.awt.EventQueue;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

/** Viajecitos SA: cliente SOAP de escritorio (Swing) que compra boletos a Aerolíneas Cóndor. */
@SpringBootApplication
public class CliescViajecitosSOAPJava {

    public static void main(String[] args) {
        new SpringApplicationBuilder(CliescViajecitosSOAPJava.class).headless(false).run(args);
        EventQueue.invokeLater(() -> {
            Ui.instalarTema();
            new Login().setVisible(true);
        });
    }
}
