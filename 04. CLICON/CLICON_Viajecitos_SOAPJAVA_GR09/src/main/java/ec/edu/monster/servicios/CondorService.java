package ec.edu.monster.servicios;

import ec.edu.monster.ws.compras.BilleteraData;
import ec.edu.monster.ws.compras.CobroEfectivoData;
import ec.edu.monster.ws.compras.CompraData;
import ec.edu.monster.ws.compras.ConversionData;
import ec.edu.monster.ws.compras.CuotaData;
import ec.edu.monster.ws.compras.FacturaData;
import ec.edu.monster.ws.compras.ItemCompra;
import ec.edu.monster.ws.compras.PagoQRData;
import ec.edu.monster.ws.compras.RegistroData;
import ec.edu.monster.ws.compras.ResultadoCompra;
import ec.edu.monster.ws.compras.ResultadoPagoEfectivo;
import ec.edu.monster.ws.compras.ResultadoPagoQR;
import ec.edu.monster.ws.compras.TasaCambioData;
import ec.edu.monster.ws.compras.ValidacionQR;
import ec.edu.monster.ws.compras.WSCompras;
import ec.edu.monster.ws.compras.WSCompras_Service;
import ec.edu.monster.ws.login.SesionData;
import ec.edu.monster.ws.login.WSLogin;
import ec.edu.monster.ws.login.WSLogin_Service;
import ec.edu.monster.ws.vuelos.AsientoData;
import ec.edu.monster.ws.vuelos.CiudadData;
import ec.edu.monster.ws.vuelos.RutaData;
import ec.edu.monster.ws.vuelos.VueloData;
import ec.edu.monster.ws.vuelos.WSVuelos;
import ec.edu.monster.ws.vuelos.WSVuelos_Service;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.WebServiceException;
import jakarta.xml.ws.soap.SOAPFaultException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Supplier;

/**
 * Cliente de los servicios SOAP de Aerolíneas Cóndor (WSLogin, WSVuelos y WSCompras).
 * Las clases de ec.edu.monster.ws.* las genera wsimport a partir de los WSDL de META-INF/wsdl.
 * La dirección del servidor sale de la propiedad condor.servidor (application.properties,
 * -Dcondor.servidor=... o la variable de entorno CONDOR_SERVIDOR).
 */
public final class CondorService {

    private static final String SERVIDOR = servidor();
    private static final WSLogin_Service LOGIN = new WSLogin_Service();
    private static final WSVuelos_Service VUELOS = new WSVuelos_Service();
    private static final WSCompras_Service COMPRAS = new WSCompras_Service();

    private CondorService() {
    }

    public static String getServidor() {
        return SERVIDOR;
    }

    // ------------------------------------------------------------------ WSLogin

    public static SesionData login(String usuario, String clave) {
        return llamar(() -> login().login(usuario, clave));
    }

    public static void logout(String sesion) {
        llamar(() -> login().logout(sesion));
    }

    // ------------------------------------------------------------------ WSVuelos

    public static List<VueloData> buscarVuelos(String origen, String destino, LocalDate fecha) {
        return llamar(() -> vuelos().buscarVuelos(origen, destino, fecha.toString()));
    }

    /** Vuelo de mayor valor, o null si no hay vuelos («Vuelo no Disponible»). */
    public static VueloData vueloMayorValor(String origen, String destino, LocalDate fecha) {
        return llamar(() -> vuelos().getVueloMayorValor(origen, destino, fecha.toString()));
    }

    public static List<AsientoData> asientos(int idVuelo) {
        return llamar(() -> vuelos().getAsientos(idVuelo));
    }

    public static List<CiudadData> ciudades() {
        return llamar(() -> vuelos().getCiudades());
    }

    public static List<RutaData> rutas() {
        return llamar(() -> vuelos().getRutas());
    }

    // ------------------------------------------------------------------ WSCompras

    public static ResultadoCompra registrarCompra(String sesion, String pasajero, String email, List<ItemCompra> detalle,
            String metodoPago, int cuotas, String claveIdempotencia, String moneda) {
        return llamar(() -> compras().registrarCompra(sesion, pasajero, email, detalle, metodoPago, cuotas, claveIdempotencia, moneda));
    }

    public static ItemCompra item(int idVuelo, String asientos) {
        ItemCompra item = new ItemCompra();
        item.setIdVuelo(idVuelo);
        item.setAsientos(asientos);
        return item;
    }

    public static TasaCambioData tasaCambio(String moneda) {
        TasaCambioData t = llamar(() -> compras().getTasaCambio(moneda));
        if (t.getCodigo() != 1) {
            throw new CondorException(t.getMensaje(), false);
        }
        return t;
    }

    public static List<CuotaData> simularCredito(BigDecimal monto, int cuotas) {
        return llamar(() -> compras().simularCredito(monto, cuotas));
    }

    public static List<CompraData> compras(String sesion) {
        return llamar(() -> compras().getCompras(sesion));
    }

    public static FacturaData factura(String sesion, int idCompra) {
        return llamar(() -> compras().getFactura(sesion, idCompra));
    }

    public static List<CuotaData> amortizacion(String sesion, int idCompra) {
        return llamar(() -> compras().getAmortizacion(sesion, idCompra));
    }

    public static List<BilleteraData> billeteras(String sesion) {
        return llamar(() -> compras().getBilleteras(sesion));
    }

    public static ValidacionQR validarQR(String sesion, String token) {
        return llamar(() -> compras().validarQR(sesion, token));
    }

    public static ResultadoPagoQR pagarQR(String sesion, String billetera, String token) {
        return llamar(() -> compras().pagarQR(sesion, billetera, token));
    }

    public static List<PagoQRData> pagosQR(String sesion) {
        return llamar(() -> compras().getPagosQR(sesion));
    }

    /** Caja: orden de pago en efectivo (EF-XXXXXXXX). Lanza CondorException si no existe o el código no es válido. */
    public static CobroEfectivoData cobroEfectivo(String sesion, String codigo) {
        CobroEfectivoData c = llamar(() -> compras().getCobroEfectivo(sesion, codigo));
        if (c.getCodigo() != 1) {
            throw new CondorException(c.getMensaje(), false);
        }
        return c;
    }

    /** Caja: cobra la orden con el monto recibido (en la moneda de la compra); devuelve el vuelto y la factura. */
    public static ResultadoPagoEfectivo pagarEfectivo(String sesion, String codigo, BigDecimal recibido) {
        ResultadoPagoEfectivo r = llamar(() -> compras().pagarEfectivo(sesion, codigo, recibido));
        if (r.getCodigo() != 1) {
            throw new CondorException(r.getMensaje(), false);
        }
        return r;
    }

    /** Conversor de moneda: Cóndor convierte con Frankfurter y guarda la conversión en el registro. */
    public static ConversionData convertirMoneda(String sesion, String origen, String destino, BigDecimal monto) {
        ConversionData c = llamar(() -> compras().convertirMoneda(sesion, origen, destino, monto));
        if (c.getCodigo() != 1) {
            throw new CondorException(c.getMensaje(), false);
        }
        return c;
    }

    /** Registro (log) de actividad: compras, pagos QR y conversiones de moneda, del más reciente al más antiguo. */
    public static List<RegistroData> registro(String sesion) {
        return llamar(() -> compras().getRegistro(sesion));
    }

    // ------------------------------------------------------------------ infraestructura

    /** Un puerto por llamada: los puertos JAX-WS no se comparten entre hilos y obtenerlos del Service es barato. */
    private static WSLogin login() {
        return configurar(LOGIN.getWSLoginPort(), "WSLogin");
    }

    private static WSVuelos vuelos() {
        return configurar(VUELOS.getWSVuelosPort(), "WSVuelos");
    }

    private static WSCompras compras() {
        return configurar(COMPRAS.getWSComprasPort(), "WSCompras");
    }

    private static <T> T configurar(T puerto, String servicio) {
        Map<String, Object> contexto = ((BindingProvider) puerto).getRequestContext();
        contexto.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, SERVIDOR + "/" + servicio);
        contexto.put("com.sun.xml.ws.connect.timeout", 15000);
        contexto.put("com.sun.xml.ws.request.timeout", 60000);
        return puerto;
    }

    private static <T> T llamar(Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (SOAPFaultException e) {
            String mensaje = e.getFault().getFaultString();
            throw new CondorException(mensaje, mensaje != null && mensaje.startsWith("Sesión no válida"));
        } catch (WebServiceException e) {
            throw new CondorException("No se pudo conectar con Aerolíneas Cóndor en " + SERVIDOR
                    + ". Revisa que Payara esté iniciado y que el WAR esté desplegado.", false);
        }
    }

    private static void llamar(Runnable operacion) {
        llamar(() -> {
            operacion.run();
            return null;
        });
    }

    private static String servidor() {
        String valor = System.getProperty("condor.servidor", System.getenv("CONDOR_SERVIDOR"));
        if (valor == null || valor.isBlank()) {
            try (InputStream in = CondorService.class.getResourceAsStream("/application.properties")) {
                Properties p = new Properties();
                if (in != null) {
                    p.load(in);
                }
                valor = p.getProperty("condor.servidor", "https://drinking-devoutly-situation.ngrok-free.dev/WS_Condor_SOAPJAVA_GR09");
            } catch (java.io.IOException e) {
                valor = "https://drinking-devoutly-situation.ngrok-free.dev/WS_Condor_SOAPJAVA_GR09";
            }
        }
        return valor.strip().replaceAll("/+$", "");
    }
}
