package ec.edu.monster.ws;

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
import ec.edu.monster.service.ComprasService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import java.math.BigDecimal;
import java.util.List;

/**
 * Servicio SOAP de Aerolíneas Cóndor para realizar la compra del vuelo y registrarla en su base de datos.
 * Incluye los mashups de crédito con amortización, factura, cambio de moneda y pagos con código QR.
 */
@WebService(serviceName = "WSCompras")
public class WSCompras {

    private final ComprasService service = new ComprasService();

    @WebMethod(operationName = "registrarCompra")
    @WebResult(name = "resultado")
    public ResultadoCompra registrarCompra(@WebParam(name = "sesion") String sesion, @WebParam(name = "pasajero") String pasajero,
            @WebParam(name = "email") String email, @WebParam(name = "detalle") List<ItemCompra> detalle,
            @WebParam(name = "metodoPago") String metodoPago, @WebParam(name = "cuotas") int cuotas,
            @WebParam(name = "claveIdempotencia") String claveIdempotencia, @WebParam(name = "moneda") String moneda) {
        return Errores.soap("registrarCompra", () -> service.registrarCompra(sesion, pasajero, email, detalle, metodoPago, cuotas, claveIdempotencia, moneda));
    }

    /** Mashup de cambio de moneda: tasa 1 USD = tasa con la que se cobra en esa moneda (Frankfurter). */
    @WebMethod(operationName = "getTasaCambio")
    @WebResult(name = "tasa")
    public TasaCambioData getTasaCambio(@WebParam(name = "moneda") String moneda) {
        return service.tasaCambio(moneda);
    }

    @WebMethod(operationName = "simularCredito")
    @WebResult(name = "cuota")
    public List<CuotaData> simularCredito(@WebParam(name = "monto") BigDecimal monto, @WebParam(name = "cuotas") int cuotas) {
        return Errores.soap("simularCredito", () -> service.simularCredito(monto, cuotas));
    }

    @WebMethod(operationName = "getCompras")
    @WebResult(name = "compra")
    public List<CompraData> getCompras(@WebParam(name = "sesion") String sesion) {
        return Errores.soap("getCompras", () -> service.compras(sesion));
    }

    @WebMethod(operationName = "getFactura")
    @WebResult(name = "factura")
    public FacturaData getFactura(@WebParam(name = "sesion") String sesion, @WebParam(name = "idCompra") int idCompra) {
        return Errores.soap("getFactura", () -> service.factura(sesion, idCompra));
    }

    @WebMethod(operationName = "getAmortizacion")
    @WebResult(name = "cuota")
    public List<CuotaData> getAmortizacion(@WebParam(name = "sesion") String sesion, @WebParam(name = "idCompra") int idCompra) {
        return Errores.soap("getAmortizacion", () -> service.amortizacion(sesion, idCompra));
    }

    @WebMethod(operationName = "getBilleteras")
    @WebResult(name = "billetera")
    public List<BilleteraData> getBilleteras(@WebParam(name = "sesion") String sesion) {
        return Errores.soap("getBilleteras", () -> service.billeteras(sesion));
    }

    @WebMethod(operationName = "validarQR")
    @WebResult(name = "validacion")
    public ValidacionQR validarQR(@WebParam(name = "sesion") String sesion, @WebParam(name = "token") String token) {
        return Errores.soap("validarQR", () -> service.validarQR(sesion, token));
    }

    @WebMethod(operationName = "pagarQR")
    @WebResult(name = "pago")
    public ResultadoPagoQR pagarQR(@WebParam(name = "sesion") String sesion, @WebParam(name = "billetera") String billetera,
            @WebParam(name = "token") String token) {
        return Errores.soap("pagarQR", () -> service.pagarQR(sesion, billetera, token));
    }

    @WebMethod(operationName = "getPagosQR")
    @WebResult(name = "pago")
    public List<PagoQRData> getPagosQR(@WebParam(name = "sesion") String sesion) {
        return Errores.soap("getPagosQR", () -> service.pagosQR(sesion));
    }

    /** Caja de Viajecitos SA: datos de una orden de pago en efectivo (EF-XXXXXXXX). */
    @WebMethod(operationName = "getCobroEfectivo")
    @WebResult(name = "cobro")
    public CobroEfectivoData getCobroEfectivo(@WebParam(name = "sesion") String sesion, @WebParam(name = "codigo") String codigo) {
        return Errores.soap("getCobroEfectivo", () -> service.cobroEfectivo(sesion, codigo));
    }

    /** Caja de Viajecitos SA: registra el pago en efectivo con el monto recibido (en la moneda de la compra) y da el vuelto. */
    @WebMethod(operationName = "pagarEfectivo")
    @WebResult(name = "pago")
    public ResultadoPagoEfectivo pagarEfectivo(@WebParam(name = "sesion") String sesion, @WebParam(name = "codigo") String codigo,
            @WebParam(name = "recibido") BigDecimal recibido) {
        return Errores.soap("pagarEfectivo", () -> service.pagarEfectivo(sesion, codigo, recibido));
    }

    /** Mashup de cambio de moneda: convierte un monto entre dos monedas y lo deja en el registro de actividad. */
    @WebMethod(operationName = "convertirMoneda")
    @WebResult(name = "conversion")
    public ConversionData convertirMoneda(@WebParam(name = "sesion") String sesion, @WebParam(name = "monedaOrigen") String monedaOrigen,
            @WebParam(name = "monedaDestino") String monedaDestino, @WebParam(name = "monto") BigDecimal monto) {
        return Errores.soap("convertirMoneda", () -> service.convertirMoneda(sesion, monedaOrigen, monedaDestino, monto));
    }

    /** Registro (log) de actividad del viajero: pagos hechos y conversiones de moneda, con moneda y tasa. */
    @WebMethod(operationName = "getRegistro")
    @WebResult(name = "registro")
    public List<RegistroData> getRegistro(@WebParam(name = "sesion") String sesion) {
        return Errores.soap("getRegistro", () -> service.registro(sesion));
    }
}
