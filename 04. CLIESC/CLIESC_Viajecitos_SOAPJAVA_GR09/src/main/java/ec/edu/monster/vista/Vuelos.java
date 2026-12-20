package ec.edu.monster.vista;

import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.ws.login.SesionData;
import ec.edu.monster.ws.vuelos.VueloData;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;

/** Funcionalidad 1 y 2: ciudad origen, ciudad destino y fecha; vuelo de mayor valor o «Vuelo no Disponible». */
public class Vuelos extends JPanel {

    private final JTextField origen = new JTextField("UIO");
    private final JTextField destino = new JTextField("GYE");
    private final JSpinner fecha;
    private final JLabel mayor = Ui.texto("Escribe los códigos de ciudad y la fecha de tu viaje.", 16, true, Ui.MARINO);
    private final JTable tabla = Ui.tabla("Vuelo", "Origen", "Destino", "Fecha y hora", "Valor", "Asientos");
    private final JButton buscar = Ui.boton("Buscar vuelos");
    private final JButton comprar = Ui.boton("Comprar vuelo seleccionado");
    private final SesionData sesion;
    private List<VueloData> vuelos = new ArrayList<>();

    public Vuelos(SesionData sesion) {
        super(new BorderLayout(0, 10));
        this.sesion = sesion;
        setOpaque(false);
        Date hoy = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date manana = Date.from(LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        fecha = new JSpinner(new SpinnerDateModel(manana, hoy, null, Calendar.DAY_OF_MONTH));
        fecha.setEditor(new JSpinner.DateEditor(fecha, "yyyy-MM-dd"));

        JPanel arriba = new JPanel();
        arriba.setOpaque(false);
        arriba.setLayout(new BoxLayout(arriba, BoxLayout.Y_AXIS));
        arriba.add(Ui.texto("Búsqueda de vuelos", 24, true, Ui.MARINO));
        arriba.add(Ui.fila(Ui.campo("Origen", origen, 120), Ui.campo("Destino", destino, 120), Ui.campo("Fecha de viaje", fecha, 160), buscar));
        mayor.setBorder(BorderFactory.createEmptyBorder(10, 4, 6, 4));
        arriba.add(mayor);

        comprar.setEnabled(false);
        add(arriba, BorderLayout.NORTH);
        add(Ui.desplazable(tabla), BorderLayout.CENTER);
        add(comprar, BorderLayout.SOUTH);

        buscar.addActionListener(e -> buscar());
        comprar.addActionListener(e -> comprar());
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && comprar.isEnabled()) {
                    comprar();
                }
            }
        });
    }

    private record Busqueda(VueloData mayor, List<VueloData> vuelos) {
    }

    private void buscar() {
        String o = origen.getText().strip().toUpperCase(Locale.ROOT);
        String d = destino.getText().strip().toUpperCase(Locale.ROOT);
        if (!o.matches("[A-Z]{3}") || !d.matches("[A-Z]{3}")) {
            Ui.error(this, "Escribe códigos de 3 letras, por ejemplo UIO y GYE.");
            return;
        }
        LocalDate dia = ((Date) fecha.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        Ui.ejecutar(buscar, () -> {
            VueloData m = CondorService.vueloMayorValor(o, d, dia);
            return new Busqueda(m, m == null ? List.of() : CondorService.buscarVuelos(o, d, dia));
        }, b -> {
            vuelos = b.vuelos();
            mayor.setText(b.mayor() == null ? "Vuelo no Disponible" : "Vuelo de mayor valor: %s, %s a %s, %s, %s".formatted(b.mayor().getNumeroVuelo(),
                    b.mayor().getCiudadOrigen(), b.mayor().getCiudadDestino(), Ui.fechaHora(b.mayor().getHoraSalida()), Ui.dinero(b.mayor().getValor())));
            Ui.llenar(tabla, vuelos, v -> new Object[]{v.getNumeroVuelo(), v.getCiudadOrigen(), v.getCiudadDestino(), Ui.fechaHora(v.getHoraSalida()),
                Ui.dinero(v.getValor()), v.getDisponibles() + " / " + v.getCapacidad()});
            comprar.setEnabled(!vuelos.isEmpty());
            if (!vuelos.isEmpty()) {
                tabla.setRowSelectionInterval(0, 0);
            }
        });
    }

    private void comprar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Ui.error(this, "Selecciona un vuelo de la tabla.");
            return;
        }
        CompraVuelo dialogo = new CompraVuelo(javax.swing.SwingUtilities.getWindowAncestor(this), sesion, vuelos.get(fila));
        dialogo.setVisible(true);
        if (dialogo.isComprado()) {
            buscar();
        }
    }
}
