package ec.edu.monster.controladores;

import ec.edu.monster.servicios.CondorException;
import ec.edu.monster.servicios.CondorService;
import ec.edu.monster.views.ConsoleView;
import ec.edu.monster.views.ConsoleView.FinEntrada;
import ec.edu.monster.ws.compras.CobroEfectivoData;
import ec.edu.monster.ws.compras.CompraData;
import ec.edu.monster.ws.compras.CuotaData;
import ec.edu.monster.ws.compras.FacturaData;
import ec.edu.monster.ws.compras.ResultadoCompra;
import ec.edu.monster.ws.compras.ResultadoPagoEfectivo;
import ec.edu.monster.ws.compras.TasaCambioData;
import ec.edu.monster.ws.login.SesionData;
import ec.edu.monster.ws.vuelos.VueloData;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Flujo de la consola: login, búsqueda (vuelo de mayor valor), compra con asientos y moneda, compras, factura, amortización,
 * conversor de moneda y registro de pagos y conversiones. */
public class ConsolaController {

    private static final BigDecimal IVA = new BigDecimal("0.15");
    private static final List<String> MONEDAS = List.of("USD", "EUR", "PEN", "COP", "MXN", "BRL", "GBP", "CAD", "CHF", "JPY");
    private final ConsoleView view = new ConsoleView();
    private String token;

    public void iniciar() {
        view.titulo("Viajecitos SA - Cliente SOAP Java de consola");
        System.out.println("Servidor: " + CondorService.getServidor());
        try {
            if (!iniciarSesion()) {
                return;
            }
            while (true) {
                String opcion = view.menu();
                if ("7".equals(opcion)) {
                    break;
                }
                try {
                    switch (opcion) {
                        case "1" -> buscarYComprar();
                        case "2" -> verCompras();
                        case "3" -> verAmortizacion(view.leerEntero("Número de compra", 1, Integer.MAX_VALUE));
                        case "4" -> convertirMoneda();
                        case "5" -> view.registro(CondorService.registro(token));
                        case "6" -> cobrarEfectivo();
                        default -> view.error("Elige una opción del 1 al 7.");
                    }
                } catch (CondorException e) {
                    view.error(e.getMessage());
                    if (e.isSesionVencida()) {
                        return;
                    }
                }
            }
            CondorService.logout(token);
            view.ok("Sesión cerrada. ¡Buen viaje!");
        } catch (FinEntrada fin) {
            // el usuario cerró la entrada
        } catch (CondorException e) {
            view.error(e.getMessage());
        }
    }

    private boolean iniciarSesion() {
        for (int intento = 1; intento <= 3; intento++) {
            SesionData s = CondorService.login(view.leer("Usuario"), view.leerClave("Clave"));
            if (s.getCodigo() == 1) {
                token = s.getSesion();
                view.ok("Hola, " + s.getNombre());
                return true;
            }
            view.error(s.getMensaje() + " Intento " + intento + "/3.");
        }
        return false;
    }

    private void buscarYComprar() {
        String origen = view.leer("Ciudad origen (ej. UIO)").toUpperCase(Locale.ROOT);
        String destino = view.leer("Ciudad destino (ej. GYE)").toUpperCase(Locale.ROOT);
        LocalDate fecha = view.leerFecha("Fecha de viaje (AAAA-MM-DD)");
        VueloData mayor = CondorService.vueloMayorValor(origen, destino, fecha);
        if (mayor == null) {
            view.aviso("Vuelo no Disponible");
            return;
        }
        List<VueloData> vuelos = CondorService.buscarVuelos(origen, destino, fecha);
        view.vuelos(mayor, vuelos);
        int n = view.leerEntero("Vuelo que quieres comprar (0 para volver)", 0, vuelos.size());
        if (n == 0) {
            return;
        }
        VueloData vuelo = vuelos.get(n - 1);

        String pasajero = view.leer("Nombre del pasajero");
        String email = view.leer("Email del pasajero");
        view.asientos(CondorService.asientos(vuelo.getIdVuelo()));
        String asientos = view.leer("Asientos separados por coma (ej. 3A,3B)").toUpperCase(Locale.ROOT);
        long cantidad = Arrays.stream(asientos.split(",")).map(String::strip).filter(a -> !a.isEmpty()).count();
        BigDecimal subtotal = vuelo.getValor().multiply(BigDecimal.valueOf(cantidad));
        BigDecimal total = subtotal.add(subtotal.multiply(IVA).setScale(2, RoundingMode.HALF_UP));
        view.aviso("Total con IVA (15%): $" + ConsoleView.dinero(total) + " USD");

        // Cobro en otra moneda: la tasa la da Aerolíneas Cóndor y es la misma con la que se registra la compra.
        TasaCambioData tasa = elegirMoneda();
        if (!"USD".equals(tasa.getMoneda())) {
            view.aviso(String.format(Locale.US, "Se cobrará %s %s (1 USD = %s %s, tasa del %s)", ConsoleView.dinero(total.multiply(tasa.getTasa())
                    .setScale(2, RoundingMode.HALF_UP)), tasa.getMoneda(), tasa.getTasa().stripTrailingZeros().toPlainString(), tasa.getMoneda(), tasa.getFecha()));
        }
        int metodo = view.leerEntero("Pago: 1 Contado, 2 Crédito, 3 Efectivo en caja, 0 Cancelar", 0, 3);
        if (metodo == 0) {
            return;
        }
        int cuotas = 0;
        if (metodo == 2) {
            cuotas = view.leerEntero("Número de cuotas (2 a 24)", 2, 24);
            view.amortizacion(CondorService.simularCredito(total, cuotas), tasa.getMoneda(), tasa.getTasa());
            if (view.leerEntero("1 Confirmar, 0 Cancelar", 0, 1) == 0) {
                return;
            }
        }
        ResultadoCompra r = CondorService.registrarCompra(token, pasajero, email, List.of(CondorService.item(vuelo.getIdVuelo(), asientos)),
                switch (metodo) { case 1 -> "CONTADO"; case 2 -> "CREDITO"; default -> "EFECTIVO"; }, cuotas, UUID.randomUUID().toString(), tasa.getMoneda());
        if (r.getCodigo() != 1) {
            view.error(r.getMensaje());
            return;
        }
        view.ok(r.getMensaje());
        if (r.getCodigoEfectivo() != null) {
            view.ordenEfectivo(CondorService.cobroEfectivo(token, r.getCodigoEfectivo()));
            return;
        }
        view.factura(CondorService.factura(token, r.getIdCompra()));
    }

    /** Caja de Viajecitos SA: busca la orden de pago en efectivo, cobra el monto recibido y muestra el vuelto y la factura. */
    private void cobrarEfectivo() {
        String codigo = view.leer("Código de la orden (EF-XXXXXXXX)");
        CobroEfectivoData orden = CondorService.cobroEfectivo(token, codigo);
        view.ordenEfectivo(orden);
        if (!"PENDIENTE".equals(orden.getEstado())) {
            return;
        }
        BigDecimal recibido;
        while (true) {
            try {
                recibido = new BigDecimal(view.leer("Monto recibido en " + orden.getMoneda()).replace(",", "."));
                break;
            } catch (NumberFormatException e) {
                view.error("Escribe un número, por ejemplo 200.00.");
            }
        }
        ResultadoPagoEfectivo pago = CondorService.pagarEfectivo(token, orden.getCodigoPago(), recibido);
        view.pagoEfectivo(pago);
        view.factura(CondorService.factura(token, pago.getIdCompra()));
    }

    private TasaCambioData elegirMoneda() {
        while (true) {
            String moneda = view.leerOpcional("Moneda de pago (" + String.join(", ", MONEDAS) + ")", "USD").toUpperCase(Locale.ROOT);
            if (!MONEDAS.contains(moneda)) {
                view.error("Elige una de las monedas de la lista.");
                continue;
            }
            try {
                return CondorService.tasaCambio(moneda);
            } catch (CondorException e) {
                view.error(e.getMessage());
            }
        }
    }

    /** Conversor de moneda: la conversión la hace Aerolíneas Cóndor y queda en el registro de actividad. */
    private void convertirMoneda() {
        String origen = leerMoneda("Moneda de origen", "USD");
        String destino = leerMoneda("Moneda de destino", "EUR");
        BigDecimal monto;
        while (true) {
            try {
                monto = new BigDecimal(view.leer("Monto en " + origen).replace(",", "."));
                break;
            } catch (NumberFormatException e) {
                view.error("Escribe un número, por ejemplo 150.50.");
            }
        }
        view.conversion(CondorService.convertirMoneda(token, origen, destino, monto));
    }

    private String leerMoneda(String etiqueta, String porDefecto) {
        while (true) {
            String moneda = view.leerOpcional(etiqueta + " (" + String.join(", ", MONEDAS) + ")", porDefecto).toUpperCase(Locale.ROOT);
            if (MONEDAS.contains(moneda)) {
                return moneda;
            }
            view.error("Elige una de las monedas de la lista.");
        }
    }

    private void verCompras() {
        List<CompraData> compras = CondorService.compras(token);
        view.compras(compras);
        if (compras.isEmpty()) {
            return;
        }
        int id = view.leerEntero("Número de compra para ver su factura (0 para volver)", 0, Integer.MAX_VALUE);
        if (id > 0) {
            view.factura(CondorService.factura(token, id));
        }
    }

    private void verAmortizacion(int idCompra) {
        FacturaData f = CondorService.factura(token, idCompra);
        String moneda = f == null || f.getMoneda() == null ? "USD" : f.getMoneda();
        BigDecimal tasa = f == null || f.getTasaCambio() == null ? BigDecimal.ONE : f.getTasaCambio();
        List<CuotaData> cuotas = CondorService.amortizacion(token, idCompra);
        view.amortizacion(cuotas, moneda, tasa);
    }
}
