package ec.edu.monster.views;

import ec.edu.monster.ws.compras.CobroEfectivoData;
import ec.edu.monster.ws.compras.CompraData;
import ec.edu.monster.ws.compras.ConversionData;
import ec.edu.monster.ws.compras.CuotaData;
import ec.edu.monster.ws.compras.DetalleFactura;
import ec.edu.monster.ws.compras.FacturaData;
import ec.edu.monster.ws.compras.RegistroData;
import ec.edu.monster.ws.compras.ResultadoPagoEfectivo;
import ec.edu.monster.ws.vuelos.AsientoData;
import ec.edu.monster.ws.vuelos.VueloData;
import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Vista de consola: lectura validada y tablas con colores ANSI. */
public class ConsoleView {

    private static final String RESET = "\u001B[0m", CIAN = "\u001B[36m", VERDE = "\u001B[32m", AMARILLO = "\u001B[33m", ROJO = "\u001B[31m";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final BufferedReader entrada = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

    /** Fin de la entrada estándar (Ctrl+Z / Ctrl+D). */
    public static class FinEntrada extends RuntimeException {
    }

    public void titulo(String texto) { color(CIAN, "\n=== " + texto + " ==="); }
    public void ok(String texto) { color(VERDE, texto); }
    public void aviso(String texto) { color(AMARILLO, texto); }
    public void error(String texto) { color(ROJO, "[ERROR] " + texto); }

    private static void color(String color, String texto) {
        System.out.println(color + texto + RESET);
    }

    public String menu() {
        titulo("Menú");
        System.out.println("1. Buscar y comprar vuelos\n2. Mis compras y facturas\n3. Tabla de amortización\n"
                + "4. Conversor de moneda\n5. Registro de pagos y cambios de moneda\n6. Cobro en efectivo (caja)\n7. Salir");
        System.out.print("Opción: ");
        return linea();
    }

    // ---------------------------------------------------------------- lectura

    private String linea() {
        try {
            String texto = entrada.readLine();
            if (texto == null) {
                throw new FinEntrada();
            }
            return texto.strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String leer(String etiqueta) {
        while (true) {
            System.out.print(etiqueta + ": ");
            String texto = linea();
            if (!texto.isEmpty()) {
                return texto;
            }
        }
    }

    /** Texto opcional: Enter devuelve el valor por defecto. */
    public String leerOpcional(String etiqueta, String porDefecto) {
        System.out.print(etiqueta + " [" + porDefecto + "]: ");
        String texto = linea();
        return texto.isEmpty() ? porDefecto : texto;
    }

    /** Sin eco cuando hay consola real (cmd, PowerShell); en NetBeans se lee como texto normal. */
    public String leerClave(String etiqueta) {
        Console consola = System.console();
        if (consola != null) {
            char[] clave = consola.readPassword(etiqueta + ": ");
            if (clave == null) {
                throw new FinEntrada();
            }
            return new String(clave);
        }
        return leer(etiqueta);
    }

    public int leerEntero(String etiqueta, int min, int max) {
        while (true) {
            try {
                int n = Integer.parseInt(leer(etiqueta));
                if (n >= min && n <= max) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // se vuelve a pedir
            }
            error(max == Integer.MAX_VALUE ? "Escribe un número válido." : "Escribe un número entre " + min + " y " + max + ".");
        }
    }

    public LocalDate leerFecha(String etiqueta) {
        while (true) {
            try {
                LocalDate fecha = LocalDate.parse(leer(etiqueta));
                if (!fecha.isBefore(LocalDate.now())) {
                    return fecha;
                }
            } catch (DateTimeParseException e) {
                // se vuelve a pedir
            }
            error("Escribe una fecha desde hoy con el formato AAAA-MM-DD.");
        }
    }

    // ---------------------------------------------------------------- formato

    public static String dinero(BigDecimal valor) {
        return valor == null ? "-" : String.format(Locale.US, "%,.2f", valor);
    }

    public static String fechaHora(String iso) {
        return iso == null ? "" : LocalDateTime.parse(iso).format(FECHA_HORA);
    }

    public static String fecha(String iso) {
        return iso == null ? "" : LocalDate.parse(iso.substring(0, 10)).format(FECHA);
    }

    // ---------------------------------------------------------------- resultados

    public void vuelos(VueloData mayor, List<VueloData> vuelos) {
        titulo("Vuelo de mayor valor");
        System.out.printf("%s  %s a %s  %s  $%s%n", mayor.getNumeroVuelo(), mayor.getCiudadOrigen(), mayor.getCiudadDestino(),
                fechaHora(mayor.getHoraSalida()), dinero(mayor.getValor()));
        titulo("Vuelos disponibles");
        System.out.printf("%2s  %-7s %-8s %-17s %10s  ASIENTOS%n", "#", "VUELO", "RUTA", "FECHA Y HORA", "VALOR");
        for (int i = 0; i < vuelos.size(); i++) {
            VueloData v = vuelos.get(i);
            System.out.printf("%2d  %-7s %s-%s  %-17s %10s  %d / %d%n", i + 1, v.getNumeroVuelo(), v.getCiudadOrigen(), v.getCiudadDestino(),
                    fechaHora(v.getHoraSalida()), dinero(v.getValor()), v.getDisponibles(), v.getCapacidad());
        }
    }

    public void asientos(List<AsientoData> asientos) {
        titulo("Asientos");
        System.out.println("Verde: disponible   Amarillo: pendiente de pago   Rojo: ocupado");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < asientos.size(); i++) {
            String c = switch (asientos.get(i).getEstado()) {
                case "DISPONIBLE" -> VERDE;
                case "PENDIENTE" -> AMARILLO;
                default -> ROJO;
            };
            sb.append(c).append(String.format("%4s", asientos.get(i).getAsiento())).append(RESET);
            if (i % 6 == 2) {
                sb.append("   ");
            }
            if (i % 6 == 5) {
                sb.append(i % 12 == 11 ? "\n" : "      |  ");
            }
        }
        System.out.println(sb);
    }

    public void factura(FacturaData f) {
        if (f == null) {
            error("No hay factura para esa compra.");
            return;
        }
        titulo("Factura " + f.getNumero());
        System.out.printf("Emitida: %s   Estado: %s   Pago: %s%nPasajero: %s (%s)%n", fechaHora(f.getFecha()), f.getEstado(),
                f.getMetodoPago(), f.getPasajero(), f.getEmail());
        for (DetalleFactura d : f.getDetalle()) {
            System.out.printf("  %s %s-%s %s  asientos %s  %d x %s = %s%n", d.getNumeroVuelo(), d.getCiudadOrigen(), d.getCiudadDestino(),
                    fechaHora(d.getHoraSalida()), d.getAsientos(), d.getCantidad(), dinero(d.getPrecioUnitario()), dinero(d.getSubtotal()));
        }
        System.out.printf("Subtotal %12s%nIVA 15%%  %12s%nTOTAL    %12s USD%n", dinero(f.getSubtotal()), dinero(f.getIva()), dinero(f.getTotal()));
        if (f.getMoneda() != null && !"USD".equals(f.getMoneda())) {
            ok(String.format(Locale.US, "Cobrado: %s %s (1 USD = %s %s)", dinero(f.getTotalMoneda()), f.getMoneda(),
                    f.getTasaCambio().stripTrailingZeros().toPlainString(), f.getMoneda()));
        }
    }

    /** Tabla de amortización; con otra moneda los valores se muestran convertidos con la tasa de la compra. */
    public void amortizacion(List<CuotaData> cuotas, String moneda, BigDecimal tasa) {
        if (cuotas.isEmpty()) {
            error("Esa compra no tiene un crédito.");
            return;
        }
        Function<BigDecimal, String> m = v -> dinero(v.multiply(tasa).setScale(2, RoundingMode.HALF_UP));
        titulo("Tabla de amortización (" + moneda + ")");
        System.out.printf("%5s %11s %9s %11s %11s  %-10s ESTADO%n", "CUOTA", "CAPITAL", "INTERÉS", "VALOR", "SALDO", "VENCE");
        BigDecimal capital = BigDecimal.ZERO, interes = BigDecimal.ZERO, total = BigDecimal.ZERO;
        for (CuotaData c : cuotas) {
            System.out.printf("%5d %11s %9s %11s %11s  %-10s %s%n", c.getNumero(), m.apply(c.getCapital()), m.apply(c.getInteres()),
                    m.apply(c.getValorCuota()), m.apply(c.getSaldo()), fecha(c.getVencimiento()), c.getEstado());
            capital = capital.add(c.getCapital());
            interes = interes.add(c.getInteres());
            total = total.add(c.getValorCuota());
        }
        System.out.printf("Capital %s   Intereses %s   Total a pagar %s %s%n", m.apply(capital), m.apply(interes), m.apply(total), moneda);
    }

    public void compras(List<CompraData> compras) {
        titulo("Mis compras");
        if (compras.isEmpty()) {
            System.out.println("Todavía no tienes compras.");
        }
        for (CompraData c : compras) {
            String moneda = c.getMoneda() == null ? "USD" : c.getMoneda();
            BigDecimal total = c.getTotalMoneda() == null ? c.getTotal() : c.getTotalMoneda();
            System.out.printf("#%-5d %s  %-22s %-8s %-11s %10s %s  %s%n", c.getIdCompra(), fechaHora(c.getFecha()), c.getVuelos(),
                    c.getMetodoPago(), c.getEstado(), dinero(total), moneda, c.getNumeroFactura() != null ? c.getNumeroFactura()
                    : c.getCodigoEfectivo() != null ? "Orden " + c.getCodigoEfectivo() + " (pagar en caja)" : "");
        }
    }

    /** Orden de pago en efectivo: se presenta en la caja de Viajecitos SA antes de que venza. */
    public void ordenEfectivo(CobroEfectivoData o) {
        titulo("Orden de pago en efectivo " + o.getCodigoPago());
        System.out.printf("Compra #%d, pasajero %s%nVuelos: %s%n", o.getIdCompra(), o.getPasajero(), o.getVuelos());
        System.out.printf(Locale.US, "A pagar: %s %s%s%n", dinero(o.getImporteMoneda()), o.getMoneda(),
                "USD".equals(o.getMoneda()) ? "" : " (" + dinero(o.getImporte()) + " USD, 1 USD = " + o.getTasaCambio().stripTrailingZeros().toPlainString() + " " + o.getMoneda() + ")");
        System.out.println("Estado: " + o.getEstado() + "   Vence: " + fechaHora(o.getExpira()));
        if ("PENDIENTE".equals(o.getEstado())) {
            aviso(o.getMensaje() + " Paga en la caja de Viajecitos SA (opción 6 del menú) antes de que venza.");
        } else {
            aviso(o.getMensaje());
        }
    }

    public void pagoEfectivo(ResultadoPagoEfectivo p) {
        ok(p.getMensaje());
        System.out.printf(Locale.US, "Recibido: %s %s   A pagar: %s %s   Vuelto: %s %s%nReferencia: %s%n", dinero(p.getRecibido()), p.getMoneda(),
                dinero(p.getImporteMoneda()), p.getMoneda(), dinero(p.getVuelto()), p.getMoneda(), p.getReferencia());
    }

    public void conversion(ConversionData c) {
        ok(String.format(Locale.US, "%s %s = %s %s   (1 %s = %s %s, guardada en el registro como CNV-%06d)",
                dinero(c.getMonto()), c.getMonedaOrigen(), dinero(c.getResultado()), c.getMonedaDestino(),
                c.getMonedaOrigen(), c.getTasa().stripTrailingZeros().toPlainString(), c.getMonedaDestino(), c.getIdConversion()));
    }

    /** Registro (log): pagos hechos y conversiones de moneda, con la moneda y la tasa usadas. */
    public void registro(List<RegistroData> registro) {
        titulo("Registro de pagos y cambios de moneda");
        if (registro.isEmpty()) {
            System.out.println("Todavía no hay pagos ni conversiones registrados.");
            return;
        }
        System.out.printf("%-16s %-15s %-36s %12s %16s %12s  %-10s %s%n", "Fecha", "Tipo", "Referencia", "USD", "Moneda", "Tasa", "Estado", "Detalle");
        for (RegistroData r : registro) {
            String tasa = r.getTasaCambio() == null ? "-" : r.getTasaCambio().stripTrailingZeros().toPlainString();
            System.out.printf("%-16s %-15s %-36s %12s %12s %-3s %12s  %-10s %s%n", fechaHora(r.getFecha()), r.getTipo(), r.getReferencia(),
                    dinero(r.getImporteUsd()), dinero(r.getImporteMoneda()), r.getMoneda(), tasa, r.getEstado(), r.getDetalle());
        }
    }
}
