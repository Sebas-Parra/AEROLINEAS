package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.compras.ConversionData;
import ec.edu.monster.ws.compras.RegistroData;
import ec.edu.monster.ws.login.SesionData;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;

/**
 * Registro (log) de actividad del viajero: los pagos hechos (compras al contado, a crédito y pagos QR) y las
 * conversiones de moneda, cada uno con la moneda y la tasa usadas. Arriba, el conversor de moneda: la conversión la
 * hace Aerolíneas Cóndor con Frankfurter y queda guardada en el registro.
 */
public class Registro extends JPanel {

    private static final String[] MONEDAS = {"USD", "EUR", "PEN", "COP", "MXN", "BRL", "GBP", "CAD", "CHF", "JPY"};

    private final JTable tabla = Ui.tabla("Fecha", "Tipo", "Referencia", "Detalle", "USD", "Moneda", "Tasa", "Estado");
    private final JComboBox<String> origen = new JComboBox<>(MONEDAS);
    private final JComboBox<String> destino = new JComboBox<>(MONEDAS);
    private final JTextField monto = new JTextField("100");
    private final JButton convertir = Ui.boton("Convertir", true);
    private final JButton actualizar = Ui.boton("Actualizar registro");
    private final JLabel resultado = Ui.texto(" ", 15, true, Ui.VERDE);
    private final SesionData sesion;

    public Registro(SesionData sesion) {
        super(new BorderLayout(0, 10));
        this.sesion = sesion;
        setOpaque(false);
        destino.setSelectedItem("EUR");

        JPanel arriba = Ui.pila();
        arriba.add(Ui.texto("Registro de pagos y cambios de moneda", 24, true, Ui.MARINO));
        arriba.add(Ui.texto("Conversor de moneda: la tasa la da Aerolíneas Cóndor (Frankfurter) y cada conversión se guarda en el registro.", 13, false, Ui.GRIS));
        arriba.add(Ui.fila(Ui.campo("Monto", monto, 140), Ui.campo("De", origen, 110), Ui.campo("A", destino, 110), convertir));
        arriba.add(resultado);
        add(arriba, BorderLayout.NORTH);
        add(Ui.desplazable(tabla), BorderLayout.CENTER);
        add(actualizar, BorderLayout.SOUTH);

        convertir.addActionListener(e -> convertir());
        monto.addActionListener(e -> convertir());
        actualizar.addActionListener(e -> cargar());
        cargar();
    }

    private void convertir() {
        BigDecimal valor;
        try {
            valor = new BigDecimal(monto.getText().strip().replace(",", "."));
        } catch (NumberFormatException e) {
            Ui.error(this, "Escribe un monto válido, por ejemplo 150.50.");
            return;
        }
        String de = (String) origen.getSelectedItem();
        String a = (String) destino.getSelectedItem();
        Ui.ejecutar(convertir, () -> CondorService.convertirMoneda(sesion.getSesion(), de, a, valor), (ConversionData c) -> {
            resultado.setText(String.format(Locale.US, "%,.2f %s = %,.2f %s   (1 %s = %s %s)", c.getMonto(), c.getMonedaOrigen(),
                    c.getResultado(), c.getMonedaDestino(), c.getMonedaOrigen(), c.getTasa().stripTrailingZeros().toPlainString(), c.getMonedaDestino()));
            cargar();
        });
    }

    private void cargar() {
        Ui.ejecutar(actualizar, () -> CondorService.registro(sesion.getSesion()), (List<RegistroData> lista) ->
                Ui.llenar(tabla, lista, r -> new Object[]{Ui.fechaHora(r.getFecha()), r.getTipo(), r.getReferencia(), r.getDetalle(),
                    Ui.dinero(r.getImporteUsd()), Ui.dinero(r.getImporteMoneda(), r.getMoneda()),
                    r.getTasaCambio() == null ? "-" : r.getTasaCambio().stripTrailingZeros().toPlainString(), r.getEstado()}));
    }
}
