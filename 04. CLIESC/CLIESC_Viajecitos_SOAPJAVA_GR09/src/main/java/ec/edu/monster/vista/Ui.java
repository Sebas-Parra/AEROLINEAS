package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorException;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

/** Colores, controles y utilidades comunes de las pantallas. */
public final class Ui {

    public static final Color MARINO = Color.decode("#1e3c72");
    public static final Color AZUL = Color.decode("#1a6fc4");
    public static final Color FONDO = Color.decode("#f6f8fb");
    public static final Color TINTA = Color.decode("#1f2a3d");
    public static final Color GRIS = Color.decode("#5d6b82");
    public static final Color VERDE = Color.decode("#157347");
    public static final Color LIBRE = Color.decode("#e3f5e9");
    public static final Color PENDIENTE = Color.decode("#ffe9c7");
    public static final Color OCUPADO = Color.decode("#fadcdc");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Ui() {
    }

    public static void instalarTema() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            // se queda el aspecto por defecto
        }
        UIManager.put("defaultFont", letra(13, false));
    }

    public static Font letra(int tamano, boolean negrita) {
        return new Font("Segoe UI", negrita ? Font.BOLD : Font.PLAIN, tamano);
    }

    public static JLabel texto(String texto, int tamano, boolean negrita, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(letra(tamano, negrita));
        l.setForeground(color);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        // margen a la derecha: algunas pantallas miden el texto en negrita un poco más ancho de lo que lo pintan
        l.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, tamano / 2 + 4));
        return l;
    }

    public static JLabel texto(String texto) {
        return texto(texto, 13, false, TINTA);
    }

    public static JButton boton(String texto, boolean primario) {
        JButton b = new BotonPlano(texto);
        b.setFont(letra(13, true));
        b.setBackground(primario ? AZUL : Color.WHITE);
        b.setForeground(primario ? Color.WHITE : AZUL);
        return b;
    }

    /** Botón plano con esquinas redondeadas que respeta su color de fondo con cualquier look and feel. */
    static class BotonPlano extends JButton {

        BotonPlano(String texto) {
            super(texto);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            Color fondo = getBackground();
            if (!isEnabled()) {
                fondo = mezclar(fondo, Color.WHITE, 0.55);
            } else if (getModel().isPressed()) {
                fondo = fondo.darker();
            } else if (getModel().isRollover()) {
                fondo = mezclar(fondo, Color.BLACK, 0.12);
            }
            g2.setColor(fondo);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            if (Color.WHITE.equals(getBackground())) {
                g2.setColor(AZUL);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }

        private static Color mezclar(Color a, Color b, double t) {
            return new Color((int) (a.getRed() * (1 - t) + b.getRed() * t), (int) (a.getGreen() * (1 - t) + b.getGreen() * t),
                    (int) (a.getBlue() * (1 - t) + b.getBlue() * t));
        }
    }

    public static JButton boton(String texto) {
        return boton(texto, true);
    }

    /** Etiqueta encima del control. */
    public static JPanel campo(String etiqueta, JComponent control, int ancho) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = texto(etiqueta, 12, true, GRIS);
        control.setAlignmentX(Component.LEFT_ALIGNMENT);
        control.setMaximumSize(new Dimension(ancho, 34));
        control.setPreferredSize(new Dimension(ancho, 34));
        p.add(l);
        p.add(control);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    public static JPanel fila(Component... controles) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component c : controles) {
            p.add(c);
        }
        return p;
    }

    public static JPanel pila() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        return p;
    }

    /** Tabla de solo lectura con la fila completa seleccionable. */
    public static JTable tabla(String... columnas) {
        JTable t = new JTable(new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        });
        t.setRowHeight(28);
        t.setFillsViewportHeight(true);
        t.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        // Nimbus ignora el color del encabezado: se pinta con un renderer propio.
        javax.swing.table.DefaultTableCellRenderer encabezado = new javax.swing.table.DefaultTableCellRenderer();
        encabezado.setBackground(AZUL);
        encabezado.setForeground(Color.WHITE);
        encabezado.setFont(letra(13, true));
        encabezado.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        t.getTableHeader().setDefaultRenderer((tabla, valor, sel, foco, fila, col) -> {
            encabezado.setText(valor == null ? "" : valor.toString());
            return encabezado;
        });
        t.setSelectionBackground(Color.decode("#d6e8fb"));
        t.setSelectionForeground(TINTA);
        return t;
    }

    public static JScrollPane desplazable(Component c) {
        JScrollPane s = new JScrollPane(c);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        s.getViewport().setBackground(Color.WHITE);
        return s;
    }

    public static <T> void llenar(JTable tabla, List<T> filas, Function<T, Object[]> columnas) {
        DefaultTableModel m = (DefaultTableModel) tabla.getModel();
        m.setRowCount(0);
        for (T f : filas) {
            m.addRow(columnas.apply(f));
        }
    }

    public static String dinero(BigDecimal valor) {
        return valor == null ? "-" : "$" + String.format(Locale.US, "%,.2f", valor);
    }

    public static String dinero(BigDecimal valor, String moneda) {
        if (moneda == null || "USD".equals(moneda)) {
            return dinero(valor);
        }
        return valor == null ? "-" : String.format(Locale.US, "%s %,.2f", moneda, valor);
    }

    public static String fechaHora(String iso) {
        return iso == null ? "" : LocalDateTime.parse(iso).format(FECHA_HORA);
    }

    public static String fecha(String iso) {
        return iso == null ? "" : LocalDate.parse(iso.substring(0, 10)).format(FECHA);
    }

    public static void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Viajecitos SA", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Ejecuta la llamada SOAP fuera del hilo de Swing, con el control deshabilitado mientras espera.
     * Si la sesión venció, cierra las ventanas y vuelve al login.
     */
    public static <T> void ejecutar(JComponent control, Callable<T> trabajo, Consumer<T> alTerminar) {
        control.setEnabled(false);
        Window ventana = SwingUtilities.getWindowAncestor(control);
        if (ventana != null) {
            ventana.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return trabajo.call();
            }

            @Override
            protected void done() {
                control.setEnabled(true);
                if (ventana != null) {
                    ventana.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    alTerminar.accept(get());
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    error(control, causa instanceof CondorException ? causa.getMessage() : "Error inesperado: " + causa);
                    if (causa instanceof CondorException ce && ce.isSesionVencida()) {
                        for (Window w : Window.getWindows()) {
                            w.dispose();
                        }
                        new Login().setVisible(true);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
