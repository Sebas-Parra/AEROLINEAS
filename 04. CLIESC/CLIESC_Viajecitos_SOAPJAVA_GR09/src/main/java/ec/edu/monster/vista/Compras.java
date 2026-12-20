package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.compras.CompraData;
import ec.edu.monster.ws.login.SesionData;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

/** Compras del viajero con su moneda de pago; abre la factura. */
public class Compras extends JPanel {

    private final JTable tabla = Ui.tabla("Compra", "Fecha", "Pasajero", "Vuelos (asientos)", "Pago", "Total", "Estado");
    private final JButton abrir = Ui.boton("Ver factura");
    private final SesionData sesion;
    private List<CompraData> compras = new ArrayList<>();

    public Compras(SesionData sesion) {
        super(new BorderLayout(0, 10));
        this.sesion = sesion;
        setOpaque(false);
        add(Ui.texto("Mis compras", 24, true, Ui.MARINO), BorderLayout.NORTH);
        add(Ui.desplazable(tabla), BorderLayout.CENTER);
        add(abrir, BorderLayout.SOUTH);
        abrir.addActionListener(e -> abrir());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    abrir();
                }
            }
        });
        Ui.ejecutar(abrir, () -> CondorService.compras(sesion.getSesion()), lista -> {
            compras = lista;
            Ui.llenar(tabla, lista, c -> new Object[]{"#" + c.getIdCompra(), Ui.fechaHora(c.getFecha()), c.getPasajero(), c.getVuelos(), c.getMetodoPago(),
                Ui.dinero(c.getTotalMoneda() == null ? c.getTotal() : c.getTotalMoneda(), c.getMoneda()),
                c.getCodigoEfectivo() == null ? c.getEstado() : c.getEstado() + " (orden " + c.getCodigoEfectivo() + ")"});
        });
    }

    private void abrir() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Ui.error(this, "Selecciona una compra.");
            return;
        }
        CompraData c = compras.get(fila);
        if (c.getNumeroFactura() == null) {
            Ui.error(this, c.getCodigoEfectivo() != null ? "Esta compra se paga en efectivo con la orden " + c.getCodigoEfectivo() + " en Caja (efectivo)."
                    : "Esta compra no se ha pagado, por eso no tiene factura.");
            return;
        }
        new Factura(SwingUtilities.getWindowAncestor(this), sesion, c.getIdCompra()).setVisible(true);
    }
}
