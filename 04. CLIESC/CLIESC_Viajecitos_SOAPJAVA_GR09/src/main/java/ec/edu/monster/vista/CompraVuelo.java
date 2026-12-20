package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.compras.CuotaData;
import ec.edu.monster.ws.compras.ResultadoCompra;
import ec.edu.monster.ws.compras.TasaCambioData;
import ec.edu.monster.ws.login.SesionData;
import ec.edu.monster.ws.vuelos.AsientoData;
import ec.edu.monster.ws.vuelos.VueloData;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Funcionalidad 3: datos del pasajero, asientos, método de pago y moneda de cobro; registra la compra en Aerolíneas Cóndor. */
public class CompraVuelo extends JDialog {

    private static final String[] MONEDAS = {"USD", "EUR", "PEN", "COP", "MXN", "BRL", "GBP", "CAD", "CHF", "JPY"};
    private static final BigDecimal IVA = new BigDecimal("0.15");
    private final SesionData sesion;
    private final VueloData vuelo;
    private final JTextField pasajero = new JTextField();
    private final JTextField email = new JTextField();
    private final JPanel cabina = new JPanel();
    private final JComboBox<String> metodo = new JComboBox<>(new String[]{"Contado", "Crédito", "Efectivo en caja"});
    private final JSpinner cuotas = new JSpinner(new SpinnerNumberModel(6, 2, 24, 1));
    private final JComboBox<String> moneda = new JComboBox<>(MONEDAS);
    private final JLabel resumen = Ui.texto(" ", 14, true, Ui.VERDE);
    private final JButton confirmar = Ui.boton("Confirmar compra");
    private final TreeSet<String> asientos = new TreeSet<>((a, b) -> a.length() != b.length() ? a.length() - b.length() : a.compareTo(b));
    private TasaCambioData tasa;
    private String clave = UUID.randomUUID().toString();
    private boolean comprado;

    public CompraVuelo(Window padre, SesionData sesion, VueloData vuelo) {
        super(padre, "Comprar vuelo " + vuelo.getNumeroVuelo(), ModalityType.APPLICATION_MODAL);
        this.sesion = sesion;
        this.vuelo = vuelo;
        setSize(600, 800);
        setLocationRelativeTo(padre);
        pasajero.setText(sesion.getNombre());
        email.setText(sesion.getEmail());

        JPanel campoCuotas = Ui.campo("Cuotas (12% anual)", cuotas, 140);
        campoCuotas.setVisible(false);
        cabina.setBackground(Color.decode("#eef5fd"));
        cabina.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel zona = new JPanel();
        zona.setOpaque(false);
        zona.add(cabina);

        JPanel pila = Ui.pila();
        pila.add(Ui.texto("%s a %s, %s, %s por asiento".formatted(vuelo.getCiudadOrigen(), vuelo.getCiudadDestino(),
                Ui.fechaHora(vuelo.getHoraSalida()), Ui.dinero(vuelo.getValor())), 15, true, Ui.MARINO));
        pila.add(Ui.fila(Ui.campo("Nombre del pasajero", pasajero, 250), Ui.campo("Email del pasajero", email, 250)));
        pila.add(Ui.texto("Asientos (verde: disponible, naranja: pendiente de pago, rojo: ocupado)"));
        javax.swing.JScrollPane scroll = Ui.desplazable(zona);
        scroll.setPreferredSize(new Dimension(540, 300));
        scroll.setMaximumSize(new Dimension(540, 300));
        pila.add(scroll);
        pila.add(Ui.fila(Ui.campo("Método de pago", metodo, 160), campoCuotas, Ui.campo("Moneda de pago", moneda, 120)));
        pila.add(Box.createVerticalStrut(8));
        pila.add(resumen);
        pila.add(Box.createVerticalStrut(8));
        pila.add(confirmar);
        add(Ui.desplazable(pila));

        metodo.addActionListener(e -> {
            campoCuotas.setVisible(metodo.getSelectedIndex() == 1);
            actualizar();
        });
        cuotas.addChangeListener(e -> actualizar());
        moneda.addActionListener(e -> cargarTasa());
        confirmar.addActionListener(e -> comprar());
        cargarAsientos();
        cargarTasa();
    }

    public boolean isComprado() {
        return comprado;
    }

    private void cargarAsientos() {
        Ui.ejecutar(cabina, () -> CondorService.asientos(vuelo.getIdVuelo()), (List<AsientoData> lista) -> {
            asientos.clear();
            cabina.removeAll();
            cabina.setLayout(new GridLayout(0, 7, 4, 4));
            for (int i = 0; i < lista.size(); i++) {
                if (i % 6 == 3) {
                    cabina.add(new JLabel()); // pasillo
                }
                AsientoData a = lista.get(i);
                JButton b = new JButton(a.getAsiento());
                b.setMargin(new Insets(2, 2, 2, 2));
                b.setPreferredSize(new Dimension(56, 34));
                b.setFocusPainted(false);
                b.setEnabled("DISPONIBLE".equals(a.getEstado()));
                b.setBackground(switch (a.getEstado()) {
                    case "DISPONIBLE" -> Ui.LIBRE;
                    case "PENDIENTE" -> Ui.PENDIENTE;
                    default -> Ui.OCUPADO;
                });
                b.addActionListener(e -> {
                    if (!asientos.remove(a.getAsiento())) {
                        if (asientos.size() == 9) {
                            Ui.error(this, "Puedes comprar hasta 9 asientos por vuelo.");
                            return;
                        }
                        asientos.add(a.getAsiento());
                    }
                    boolean elegido = asientos.contains(a.getAsiento());
                    b.setBackground(elegido ? Ui.AZUL : Ui.LIBRE);
                    b.setForeground(elegido ? Color.WHITE : Ui.TINTA);
                    actualizar();
                });
                cabina.add(b);
            }
            cabina.revalidate();
            cabina.repaint();
            actualizar();
        });
    }

    /** La tasa la da Aerolíneas Cóndor (Frankfurter); la misma se usa al registrar la compra. */
    private void cargarTasa() {
        tasa = null;
        actualizar();
        String codigo = (String) moneda.getSelectedItem();
        Ui.ejecutar(moneda, () -> CondorService.tasaCambio(codigo), t -> {
            if (codigo.equals(moneda.getSelectedItem())) {
                tasa = t;
                actualizar();
            }
        });
    }

    private BigDecimal total() {
        BigDecimal subtotal = vuelo.getValor().multiply(BigDecimal.valueOf(asientos.size()));
        return subtotal.add(subtotal.multiply(IVA).setScale(2, RoundingMode.HALF_UP));
    }

    private BigDecimal enMoneda(BigDecimal dolares) {
        return dolares.multiply(tasa.getTasa()).setScale(2, RoundingMode.HALF_UP);
    }

    private void actualizar() {
        clave = UUID.randomUUID().toString(); // cambió la compra
        if (asientos.isEmpty()) {
            resumen.setText("Selecciona tus asientos.");
        } else if (tasa == null) {
            resumen.setText("Consultando la tasa de cambio...");
        } else {
            String texto = "Asientos %s. Total con IVA: %s".formatted(String.join(", ", asientos), Ui.dinero(enMoneda(total()), tasa.getMoneda()));
            if (!"USD".equals(tasa.getMoneda())) {
                texto += String.format(Locale.US, " (%s; 1 USD = %s %s)", Ui.dinero(total()), tasa.getTasa().stripTrailingZeros().toPlainString(), tasa.getMoneda());
            }
            resumen.setText("<html>" + texto + "</html>");
        }
        boolean listo = !asientos.isEmpty() && tasa != null;
        confirmar.setEnabled(listo);
        confirmar.setText(listo ? "Confirmar compra: " + Ui.dinero(enMoneda(total()), tasa.getMoneda()) : "Confirmar compra");
    }

    private void comprar() {
        String tipo = switch (metodo.getSelectedIndex()) { case 1 -> "CREDITO"; case 2 -> "EFECTIVO"; default -> "CONTADO"; };
        int n = (Integer) cuotas.getValue();
        TasaCambioData t = tasa;
        BigDecimal total = total();
        String detalle = String.join(",", asientos);
        Ui.ejecutar(confirmar, () -> "CREDITO".equals(tipo) ? CondorService.simularCredito(total, n) : List.<CuotaData>of(), plan -> {
            if ("CREDITO".equals(tipo)) {
                BigDecimal intereses = plan.stream().map(CuotaData::getInteres).reduce(BigDecimal.ZERO, BigDecimal::add);
                String pregunta = "%d cuotas de %s.%nIntereses: %s%n%n¿Confirmas la compra a crédito?".formatted(plan.size(),
                        Ui.dinero(enMoneda(plan.getFirst().getValorCuota()), t.getMoneda()), Ui.dinero(enMoneda(intereses), t.getMoneda()));
                if (JOptionPane.showConfirmDialog(this, pregunta, getTitle(), JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
                    return;
                }
            }
            String claveCompra = clave;
            Ui.ejecutar(confirmar, () -> CondorService.registrarCompra(sesion.getSesion(), pasajero.getText(), email.getText(),
                    List.of(CondorService.item(vuelo.getIdVuelo(), detalle)), tipo, "CREDITO".equals(tipo) ? n : 0, claveCompra, t.getMoneda()),
                    (ResultadoCompra r) -> {
                        if (r.getCodigo() != 1) {
                            Ui.error(this, r.getMensaje());
                            if (r.getMensaje().contains("asiento")) {
                                cargarAsientos();
                            }
                            return;
                        }
                        comprado = true;
                        if (r.getCodigoEfectivo() != null) {
                            JOptionPane.showMessageDialog(this, "Orden de pago en efectivo: " + r.getCodigoEfectivo() + "\n\nA pagar: "
                                    + Ui.dinero(r.getTotalMoneda(), r.getMoneda()) + "\nVence: " + Ui.fechaHora(r.getExpiraQR())
                                    + "\n\n" + r.getMensaje(), "Pago en efectivo", JOptionPane.INFORMATION_MESSAGE);
                            dispose();
                            return;
                        }
                        new Factura(this, sesion, r.getIdCompra()).setVisible(true);
                        dispose();
                    });
        });
    }
}
