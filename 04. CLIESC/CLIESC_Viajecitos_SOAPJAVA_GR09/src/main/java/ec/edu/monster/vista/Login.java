package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.login.SesionData;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Image;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

/** Inicio de sesión de Viajecitos SA contra WSLogin. */
public class Login extends JFrame {

    private final JTextField usuario = new JTextField();
    private final JPasswordField clave = new JPasswordField();
    private final JLabel aviso = Ui.texto(" ", 12, false, new Color(178, 34, 34));

    public Login() {
        super("Viajecitos SA");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(900, 520);
        setResizable(false);
        setLocationRelativeTo(null);

        Image foto = new ImageIcon(Login.class.getResource("/img/hero.jpg")).getImage();
        JPanel fondo = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // Cubre todo el panel sin deformar la foto.
                double escala = Math.max((double) getWidth() / foto.getWidth(null), (double) getHeight() / foto.getHeight(null));
                int ancho = (int) (foto.getWidth(null) * escala), alto = (int) (foto.getHeight(null) * escala);
                g.drawImage(foto, getWidth() - ancho, (getHeight() - alto) / 2, ancho, alto, null);
            }
        };

        JButton entrar = Ui.boton("Iniciar sesión");
        entrar.setMaximumSize(new Dimension(300, 42));
        JPanel pila = Ui.pila();
        pila.setBorder(BorderFactory.createEmptyBorder(80, 36, 20, 36));
        pila.setPreferredSize(new Dimension(380, 520));
        pila.add(Ui.texto("Viajecitos SA", 26, true, Ui.MARINO));
        pila.add(Ui.texto("<html>Inicia sesión para comprar tus vuelos.</html>", 13, false, Ui.GRIS));
        pila.add(Box.createVerticalStrut(18));
        pila.add(Ui.campo("Usuario", usuario, 300));
        pila.add(Box.createVerticalStrut(10));
        pila.add(Ui.campo("Contraseña", clave, 300));
        pila.add(Box.createVerticalStrut(18));
        pila.add(entrar);
        pila.add(Box.createVerticalStrut(10));
        pila.add(aviso);
        pila.add(Box.createVerticalGlue());
        pila.add(Ui.texto("Servidor: " + CondorService.getServidor(), 10, false, Ui.GRIS));

        add(fondo, BorderLayout.CENTER);
        add(pila, BorderLayout.EAST);
        getRootPane().setDefaultButton(entrar);
        entrar.addActionListener(e -> entrar(entrar));
    }

    private void entrar(JButton entrar) {
        aviso.setText(" ");
        String u = usuario.getText().strip();
        String c = new String(clave.getPassword());
        if (u.isEmpty() || c.isEmpty()) {
            aviso.setText("Escribe tu usuario y tu contraseña.");
            return;
        }
        Ui.ejecutar(entrar, () -> CondorService.login(u, c), (SesionData s) -> {
            if (s.getCodigo() != 1) {
                aviso.setText(s.getMensaje());
                return;
            }
            dispose();
            new Home(s).setVisible(true);
        });
    }
}
