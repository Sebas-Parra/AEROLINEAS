package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.login.SesionData;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

/** Ventana principal: menú lateral con Vuelos, Mis compras, Registro y monedas, Caja (efectivo) y Cerrar sesión. */
public class Home extends JFrame {

    private final JPanel contenedor = new JPanel(new BorderLayout());
    private final List<JButton> botones = new ArrayList<>();
    private final SesionData sesion;

    public Home(SesionData sesion) {
        super("Viajecitos SA");
        this.sesion = sesion;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1180, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);

        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Ui.MARINO);
        menu.setPreferredSize(new Dimension(215, 0));
        menu.setBorder(BorderFactory.createEmptyBorder(18, 10, 10, 10));
        menu.add(Ui.texto("Viajecitos SA", 20, true, Color.WHITE));
        menu.add(Ui.texto(sesion.getNombre(), 13, false, Color.decode("#dbe6fb")));
        menu.add(Box.createVerticalStrut(20));
        opcion(menu, "Vuelos", () -> new Vuelos(sesion));
        opcion(menu, "Mis compras", () -> new Compras(sesion));
        opcion(menu, "Registro y monedas", () -> new Registro(sesion));
        opcion(menu, "Caja (efectivo)", () -> new CajaEfectivo(sesion));
        menu.add(Box.createVerticalStrut(30));
        JButton salir = botonMenu("Cerrar sesión");
        salir.addActionListener(e -> {
            cerrarSesion();
            dispose();
            new Login().setVisible(true);
        });
        menu.add(salir);

        contenedor.setBackground(Ui.FONDO);
        contenedor.setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));
        add(menu, BorderLayout.WEST);
        add(contenedor, BorderLayout.CENTER);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrarSesion();
            }
        });
        botones.getFirst().doClick();
    }

    private void opcion(JPanel menu, String texto, Supplier<JComponent> vista) {
        JButton b = botonMenu(texto);
        b.addActionListener(e -> abrir(b, vista.get()));
        botones.add(b);
        menu.add(b);
        menu.add(Box.createVerticalStrut(4));
    }

    private static JButton botonMenu(String texto) {
        JButton b = Ui.boton(texto);
        b.setBackground(Ui.MARINO);
        b.setForeground(Color.WHITE);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorderPainted(false);
        b.setMaximumSize(new Dimension(195, 44));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    private void abrir(JButton boton, JComponent vista) {
        for (JButton b : botones) {
            b.setBackground(b == boton ? Ui.AZUL : Ui.MARINO);
        }
        contenedor.removeAll();
        contenedor.add(vista, BorderLayout.CENTER);
        contenedor.revalidate();
        contenedor.repaint();
    }

    private void cerrarSesion() {
        try {
            CondorService.logout(sesion.getSesion());
        } catch (RuntimeException e) {
            // la sesión vence sola
        }
    }
}
