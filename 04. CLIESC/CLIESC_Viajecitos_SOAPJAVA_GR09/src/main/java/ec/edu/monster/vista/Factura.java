package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.compras.CuotaData;
import ec.edu.monster.ws.compras.FacturaData;
import ec.edu.monster.ws.login.SesionData;
import java.awt.Dimension;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

/** Factura de la compra; los valores en dólares y el total cobrado en la moneda elegida. */
public class Factura extends JDialog {

    public Factura(Window padre, SesionData sesion, int idCompra) {
        super(padre, "Detalle de factura", ModalityType.APPLICATION_MODAL);
        setSize(900, 520);
        setLocationRelativeTo(padre);
        JPanel pila = Ui.pila();
        add(Ui.desplazable(pila));
        Ui.ejecutar(pila, () -> CondorService.factura(sesion.getSesion(), idCompra), (FacturaData f) -> {
            if (f == null) {
                pila.add(Ui.texto("Esta compra todavía no tiene factura."));
                pila.revalidate();
                return;
            }
            JTable tabla = Ui.tabla("Vuelo", "Origen", "Destino", "Fecha y hora", "Asientos", "Precio unitario", "Subtotal");
            Ui.llenar(tabla, f.getDetalle(), d -> new Object[]{d.getNumeroVuelo(), d.getCiudadOrigen(), d.getCiudadDestino(), Ui.fechaHora(d.getHoraSalida()),
                d.getAsientos(), Ui.dinero(d.getPrecioUnitario()), Ui.dinero(d.getSubtotal())});
            JScrollPane scroll = Ui.desplazable(tabla);
            scroll.setPreferredSize(new Dimension(840, 160));
            scroll.setMaximumSize(new Dimension(840, 160));
            pila.add(Ui.texto("Factura " + f.getNumero(), 22, true, Ui.MARINO));
            pila.add(Ui.texto("Emitida el %s. Estado: %s. Pago: %s.".formatted(Ui.fechaHora(f.getFecha()), f.getEstado(), f.getMetodoPago())));
            pila.add(Ui.texto("Pasajero: %s (%s)".formatted(f.getPasajero(), f.getEmail())));
            pila.add(Box.createVerticalStrut(8));
            pila.add(scroll);
            pila.add(Box.createVerticalStrut(8));
            pila.add(Ui.texto("Subtotal: %s     IVA 15%%: %s".formatted(Ui.dinero(f.getSubtotal()), Ui.dinero(f.getIva()))));
            pila.add(Ui.texto("Total: " + Ui.dinero(f.getTotal()) + " USD", 18, true, Ui.VERDE));
            String moneda = f.getMoneda() == null ? "USD" : f.getMoneda();
            BigDecimal tasa = f.getTasaCambio() == null ? BigDecimal.ONE : f.getTasaCambio();
            if (!"USD".equals(moneda)) {
                pila.add(Ui.texto(String.format(Locale.US, "Moneda de pago: %s. Cobrado: %s (1 USD = %s %s)", moneda, Ui.dinero(f.getTotalMoneda(), moneda),
                        tasa.stripTrailingZeros().toPlainString(), moneda), 15, true, Ui.MARINO));
            }
            if ("CREDITO".equals(f.getMetodoPago())) {
                JButton ver = Ui.boton("Ver tabla de amortización");
                ver.addActionListener(e -> new Amortizacion(this, sesion, idCompra, moneda, tasa).setVisible(true));
                pila.add(Box.createVerticalStrut(8));
                pila.add(ver);
            }
            pila.revalidate();
            pila.repaint();
        });
    }

    /** Tabla de amortización del crédito (sistema francés, 12 % anual), en la moneda de la compra. */
    static class Amortizacion extends JDialog {

        Amortizacion(Window padre, SesionData sesion, int idCompra, String moneda, BigDecimal tasa) {
            super(padre, "Tabla de amortización", ModalityType.APPLICATION_MODAL);
            setSize(820, 560);
            setLocationRelativeTo(padre);
            JPanel pila = Ui.pila();
            add(pila);
            Ui.ejecutar(pila, () -> CondorService.amortizacion(sesion.getSesion(), idCompra), (List<CuotaData> cuotas) -> {
                java.util.function.Function<BigDecimal, String> m = v -> Ui.dinero(v.multiply(tasa).setScale(2, RoundingMode.HALF_UP), moneda);
                JTable tabla = Ui.tabla("Cuota", "Capital", "Interés", "Valor cuota", "Saldo restante", "Vencimiento", "Estado");
                Ui.llenar(tabla, cuotas, c -> new Object[]{c.getNumero(), m.apply(c.getCapital()), m.apply(c.getInteres()), m.apply(c.getValorCuota()),
                    m.apply(c.getSaldo()), Ui.fecha(c.getVencimiento()), c.getEstado()});
                BigDecimal capital = cuotas.stream().map(CuotaData::getCapital).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal interes = cuotas.stream().map(CuotaData::getInteres).reduce(BigDecimal.ZERO, BigDecimal::add);
                pila.add(Ui.texto("Capital %s     Intereses %s     Total a pagar %s".formatted(m.apply(capital), m.apply(interes), m.apply(capital.add(interes))),
                        15, true, Ui.MARINO));
                pila.add(Box.createVerticalStrut(8));
                pila.add(Ui.desplazable(tabla));
                pila.revalidate();
            });
        }
    }
}
