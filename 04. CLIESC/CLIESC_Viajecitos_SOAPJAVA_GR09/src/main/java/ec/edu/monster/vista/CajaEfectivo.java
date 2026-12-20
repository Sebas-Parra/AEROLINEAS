package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.compras.CobroEfectivoData;
import ec.edu.monster.ws.compras.ResultadoPagoEfectivo;
import ec.edu.monster.ws.login.SesionData;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Caja de Viajecitos SA: el cajero busca la orden de pago en efectivo (EF-XXXXXXXX), escribe el monto que entregó el
 * cliente en la moneda de la compra y Aerolíneas Cóndor confirma la compra, emite la factura y calcula el vuelto.
 */
public class CajaEfectivo extends JPanel {

    private final JTextField codigo = new JTextField();
    private final JTextField recibido = new JTextField();
    private final JButton buscar = Ui.boton("Buscar orden", true);
    private final JButton cobrar = Ui.boton("Cobrar", true);
    private final JLabel orden = Ui.texto(" ", 14, false, Ui.TINTA);
    private final JLabel resultado = Ui.texto(" ", 15, true, Ui.VERDE);
    private final SesionData sesion;
    private CobroEfectivoData actual;
    private int idCompraPagada;

    public CajaEfectivo(SesionData sesion) {
        super(new BorderLayout(0, 10));
        this.sesion = sesion;
        setOpaque(false);
        JButton factura = Ui.boton("Ver factura");
        factura.setVisible(false);

        JPanel pila = Ui.pila();
        pila.add(Ui.texto("Cobro en efectivo (caja)", 24, true, Ui.MARINO));
        pila.add(Ui.texto("Busca la orden que el cliente recibió al comprar con \"Efectivo en caja\" y cobra en la moneda de la compra.", 13, false, Ui.GRIS));
        pila.add(Ui.fila(Ui.campo("Código de la orden", codigo, 200), buscar));
        pila.add(orden);
        pila.add(Ui.fila(Ui.campo("Monto recibido", recibido, 160), cobrar, factura));
        pila.add(resultado);
        add(pila, BorderLayout.NORTH);
        cobrar.setEnabled(false);

        buscar.addActionListener(e -> buscar());
        codigo.addActionListener(e -> buscar());
        cobrar.addActionListener(e -> cobrar(factura));
        recibido.addActionListener(e -> { if (cobrar.isEnabled()) cobrar(factura); });
        factura.addActionListener(e -> new Factura(SwingUtilities.getWindowAncestor(this), sesion, idCompraPagada).setVisible(true));
    }

    private void buscar() {
        String texto = codigo.getText();
        resultado.setText(" ");
        Ui.ejecutar(buscar, () -> CondorService.cobroEfectivo(sesion.getSesion(), texto), (CobroEfectivoData o) -> {
            actual = o;
            String conversion = "USD".equals(o.getMoneda()) ? "" : " (" + Ui.dinero(o.getImporte()) + ", 1 USD = "
                    + o.getTasaCambio().stripTrailingZeros().toPlainString() + " " + o.getMoneda() + ")";
            orden.setText("<html><b>" + o.getCodigoPago() + "</b> · compra #" + o.getIdCompra() + " · " + o.getPasajero() + "<br>"
                    + o.getVuelos() + "<br>A pagar: <b>" + Ui.dinero(o.getImporteMoneda(), o.getMoneda()) + "</b>" + conversion
                    + "<br>Estado: <b>" + o.getEstado() + "</b> · vence " + Ui.fechaHora(o.getExpira()) + " · " + o.getMensaje() + "</html>");
            boolean pendiente = "PENDIENTE".equals(o.getEstado());
            cobrar.setEnabled(pendiente);
            if (pendiente) {
                recibido.setText(o.getImporteMoneda().toPlainString());
                recibido.requestFocusInWindow();
                recibido.selectAll();
            }
        });
    }

    private void cobrar(JButton factura) {
        BigDecimal monto;
        try {
            monto = new BigDecimal(recibido.getText().strip().replace(",", "."));
        } catch (NumberFormatException e) {
            Ui.error(this, "Escribe el monto recibido, por ejemplo 200.00.");
            return;
        }
        String codigoPago = actual.getCodigoPago();
        Ui.ejecutar(cobrar, () -> CondorService.pagarEfectivo(sesion.getSesion(), codigoPago, monto), (ResultadoPagoEfectivo p) -> {
            idCompraPagada = p.getIdCompra();
            resultado.setText("<html>" + p.getMensaje() + "<br>Recibido " + Ui.dinero(p.getRecibido(), p.getMoneda()) + " · a pagar "
                    + Ui.dinero(p.getImporteMoneda(), p.getMoneda()) + " · <b>vuelto " + Ui.dinero(p.getVuelto(), p.getMoneda())
                    + "</b><br>Referencia " + p.getReferencia() + "</html>");
            cobrar.setEnabled(false);
            factura.setVisible(true);
            orden.setText(" ");
        });
    }
}
