package ec.edu.monster.service;

import ec.edu.monster.dao.ComprasRepository;
import ec.edu.monster.dao.EfectivoRepository;
import ec.edu.monster.dao.MashupRepository;
import ec.edu.monster.dao.RegistroRepository;
import ec.edu.monster.model.BilleteraData;
import ec.edu.monster.model.CobroEfectivoData;
import ec.edu.monster.model.CompraData;
import ec.edu.monster.model.ConversionData;
import ec.edu.monster.model.CuotaData;
import ec.edu.monster.model.FacturaData;
import ec.edu.monster.model.ItemCompra;
import ec.edu.monster.model.PagoQRData;
import ec.edu.monster.model.RegistroData;
import ec.edu.monster.model.ResultadoCompra;
import ec.edu.monster.model.ResultadoPagoEfectivo;
import ec.edu.monster.model.ResultadoPagoQR;
import ec.edu.monster.model.TasaCambioData;
import ec.edu.monster.model.ValidacionQR;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** Reglas de negocio de la compra, el crédito, la factura y los pagos QR. */
public class ComprasService {

    private static final int MAX_ASIENTOS = 9;
    private static final int MAX_VUELOS = 5;
    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private final ComprasRepository repository = new ComprasRepository();
    private final MashupRepository mashup = new MashupRepository();
    private final RegistroRepository registro = new RegistroRepository();
    private final EfectivoRepository efectivo = new EfectivoRepository();

    public ResultadoCompra registrarCompra(String sesion, String pasajero, String email, List<ItemCompra> detalle,
            String metodoPago, int cuotas, String claveIdempotencia, String moneda) throws SQLException {
        int usuario = SesionStore.validar(sesion);
        try {
            String codigoMoneda = TasasCambio.normalizar(moneda);
            String nombre = pasajero == null ? "" : pasajero.strip();
            String correo = email == null ? "" : email.strip();
            String metodo = metodoPago == null ? "" : metodoPago.strip().toUpperCase(Locale.ROOT);
            String clave = claveIdempotencia == null || claveIdempotencia.isBlank() ? UUID.randomUUID().toString() : claveIdempotencia.strip();
            if (nombre.length() < 3 || nombre.length() > 100) {
                throw new NegocioException("Escribe el nombre del pasajero (de 3 a 100 caracteres).");
            }
            if (correo.length() > 120 || !CORREO.matcher(correo).matches()) {
                throw new NegocioException("El correo del pasajero no es válido.");
            }
            if (!List.of("CONTADO", "CREDITO", "QR", "EFECTIVO").contains(metodo)) {
                throw new NegocioException("El método de pago debe ser CONTADO, CREDITO, QR o EFECTIVO.");
            }
            if ("CREDITO".equals(metodo)) {
                validarCuotas(cuotas);
            }
            if (clave.length() > 64) {
                throw new NegocioException("La clave de idempotencia no puede superar 64 caracteres.");
            }
            Map<Integer, List<String>> asientos = asientos(detalle);
            // La tasa la fija el servidor con Frankfurter antes de abrir la transacción.
            TasaCambioData tasa = TasasCambio.obtener(codigoMoneda);
            return repository.registrar(usuario, nombre, correo, asientos, metodo, cuotas, clave, tasa.getMoneda(), tasa.getTasa());
        } catch (NegocioException e) {
            ResultadoCompra r = new ResultadoCompra();
            r.setCodigo(-1);
            r.setMensaje(e.getMessage());
            return r;
        }
    }

    public TasaCambioData tasaCambio(String moneda) {
        try {
            return TasasCambio.obtener(moneda);
        } catch (NegocioException e) {
            TasaCambioData t = new TasaCambioData();
            t.setCodigo(-1);
            t.setMensaje(e.getMessage());
            t.setMoneda(moneda == null ? "" : moneda.strip().toUpperCase(Locale.ROOT));
            t.setTasa(BigDecimal.ZERO);
            return t;
        }
    }

    public List<CuotaData> simularCredito(BigDecimal monto, int cuotas) {
        validarCuotas(cuotas);
        if (monto == null || monto.signum() <= 0 || monto.compareTo(new BigDecimal("1000000")) > 0) {
            throw new NegocioException("El monto del crédito no es válido.");
        }
        return ComprasRepository.calcularAmortizacion(monto.setScale(2, RoundingMode.HALF_UP), cuotas, LocalDate.now());
    }

    public List<CompraData> compras(String sesion) throws SQLException {
        return repository.compras(SesionStore.validar(sesion));
    }

    public FacturaData factura(String sesion, int idCompra) throws SQLException {
        return repository.factura(SesionStore.validar(sesion), idCompra);
    }

    public List<CuotaData> amortizacion(String sesion, int idCompra) throws SQLException {
        return repository.amortizacion(SesionStore.validar(sesion), idCompra);
    }

    public List<BilleteraData> billeteras(String sesion) throws SQLException {
        return mashup.billeteras(SesionStore.validar(sesion));
    }

    public ValidacionQR validarQR(String sesion, String token) throws SQLException {
        SesionStore.validar(sesion);
        return mashup.validar(token);
    }

    public ResultadoPagoQR pagarQR(String sesion, String billetera, String token) throws SQLException {
        int usuario = SesionStore.validar(sesion);
        try {
            return mashup.pagar(usuario, billetera, token);
        } catch (NegocioException e) {
            ResultadoPagoQR r = new ResultadoPagoQR();
            r.setCodigo(-1);
            r.setMensaje(e.getMessage());
            return r;
        }
    }

    public List<PagoQRData> pagosQR(String sesion) throws SQLException {
        return mashup.pagos(SesionStore.validar(sesion));
    }

    /**
     * Conversor de moneda con registro: convierte el monto con las tasas de Frankfurter (base USD) y guarda la
     * conversión en CONVERSIONES para que aparezca en el registro de actividad del viajero.
     */
    public ConversionData convertirMoneda(String sesion, String origen, String destino, BigDecimal monto) throws SQLException {
        int usuario = SesionStore.validar(sesion);
        try {
            String de = TasasCambio.normalizar(origen);
            String a = TasasCambio.normalizar(destino);
            if (de.equals(a)) {
                throw new NegocioException("Elige dos monedas distintas.");
            }
            if (monto == null || monto.signum() <= 0 || monto.compareTo(new BigDecimal("1000000000")) >= 0) {
                throw new NegocioException("El monto debe ser mayor que 0 y menor que 1.000.000.000.");
            }
            BigDecimal importe = monto.setScale(2, RoundingMode.HALF_UP);
            // Frankfurter da 1 USD = t monedas; entre dos monedas cualesquiera la tasa es tDestino / tOrigen.
            BigDecimal tasa = TasasCambio.obtener(a).getTasa()
                    .divide(TasasCambio.obtener(de).getTasa(), 6, RoundingMode.HALF_UP);
            return registro.convertir(usuario, de, a, importe, tasa, TasasCambio.convertir(importe, tasa));
        } catch (NegocioException e) {
            ConversionData c = new ConversionData();
            c.setCodigo(-1);
            c.setMensaje(e.getMessage());
            return c;
        }
    }

    /** Caja de Viajecitos SA: consulta una orden de pago en efectivo por su código. */
    public CobroEfectivoData cobroEfectivo(String sesion, String codigo) throws SQLException {
        SesionStore.validar(sesion);
        return efectivo.buscar(codigo);
    }

    /** Caja de Viajecitos SA: cobra la orden en efectivo, confirma la compra, emite la factura y calcula el vuelto. */
    public ResultadoPagoEfectivo pagarEfectivo(String sesion, String codigo, BigDecimal recibido) throws SQLException {
        int cajero = SesionStore.validar(sesion);
        try {
            return efectivo.pagar(cajero, codigo, recibido);
        } catch (NegocioException e) {
            ResultadoPagoEfectivo r = new ResultadoPagoEfectivo();
            r.setCodigo(-1);
            r.setMensaje(e.getMessage());
            return r;
        }
    }

    /** Registro de actividad: compras, pagos QR, pagos en efectivo y conversiones, del más reciente al más antiguo. */
    public List<RegistroData> registro(String sesion) throws SQLException {
        return registro.registro(SesionStore.validar(sesion));
    }

    private static void validarCuotas(int cuotas) {
        if (cuotas < 2 || cuotas > 24) {
            throw new NegocioException("El crédito se paga entre 2 y 24 cuotas mensuales.");
        }
    }

    /** Agrupa por vuelo los asientos pedidos y rechaza repetidos. */
    static Map<Integer, List<String>> asientos(List<ItemCompra> detalle) {
        Map<Integer, List<String>> porVuelo = new LinkedHashMap<>();
        for (ItemCompra item : detalle == null ? List.<ItemCompra>of() : detalle) {
            List<String> lista = porVuelo.computeIfAbsent(item.getIdVuelo(), k -> new ArrayList<>());
            String texto = item.getAsientos() == null ? "" : item.getAsientos().toUpperCase(Locale.ROOT);
            Arrays.stream(texto.split(",")).map(String::strip).filter(a -> !a.isEmpty()).forEach(lista::add);
        }
        if (porVuelo.isEmpty() || porVuelo.values().stream().anyMatch(List::isEmpty)) {
            throw new NegocioException("Selecciona al menos un asiento en cada vuelo.");
        }
        if (porVuelo.size() > MAX_VUELOS) {
            throw new NegocioException("Puedes comprar hasta " + MAX_VUELOS + " vuelos a la vez.");
        }
        if (porVuelo.values().stream().anyMatch(a -> a.size() > MAX_ASIENTOS)) {
            throw new NegocioException("Puedes comprar hasta " + MAX_ASIENTOS + " asientos por vuelo.");
        }
        if (porVuelo.values().stream().anyMatch(a -> new HashSet<>(a).size() != a.size())) {
            throw new NegocioException("Hay asientos repetidos.");
        }
        return porVuelo;
    }
}
