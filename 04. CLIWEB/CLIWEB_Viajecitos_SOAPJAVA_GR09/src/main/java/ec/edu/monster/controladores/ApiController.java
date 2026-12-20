package ec.edu.monster.controladores;

import ec.edu.monster.servicios.CondorException;
import ec.edu.monster.servicios.CondorService;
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
import ec.edu.monster.ws.login.SesionData;
import ec.edu.monster.ws.vuelos.AsientoData;
import ec.edu.monster.ws.vuelos.CiudadData;
import ec.edu.monster.ws.vuelos.RutaData;
import ec.edu.monster.ws.vuelos.VueloData;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * API JSON que usa la página (static/js/site.js y mashup.js). Cada ruta llama a una operación SOAP de
 * Aerolíneas Cóndor. La sesión viaja en una cookie HttpOnly que JavaScript no puede leer.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private static final String COOKIE = "viajecitos_sesion";

    public record LoginRequest(String usuario, String clave) {
    }

    public record ItemRequest(int idVuelo, String asientos) {
    }

    public record CompraRequest(String pasajero, String email, List<ItemRequest> detalle, String metodoPago, int cuotas,
            String claveIdempotencia, String moneda) {
    }

    public record PagoRequest(String billetera, String token) {
    }

    public record ConversionRequest(String origen, String destino, BigDecimal monto) {
    }

    public record EfectivoRequest(String codigo, BigDecimal recibido) {
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest datos, HttpServletRequest request) {
        SesionData s = CondorService.login(datos.usuario() == null ? "" : datos.usuario().strip(), datos.clave() == null ? "" : datos.clave());
        if (s.getCodigo() != 1) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", s.getMensaje()));
        }
        ResponseCookie cookie = ResponseCookie.from(COOKIE, s.getSesion()).httpOnly(true).sameSite("Strict").secure(request.isSecure())
                .path("/").maxAge(Duration.ofHours(8)).build();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(Map.of("nombre", s.getNombre(), "email", s.getEmail()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        ResponseCookie borrar = ResponseCookie.from(COOKIE, "").path("/").maxAge(0).build();
        try {
            CondorService.logout(sesion);
        } catch (CondorException e) {
            // la sesión vence sola
        }
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, borrar.toString()).build();
    }

    // ------------------------------------------------------------------ vuelos

    @GetMapping("/ciudades")
    public List<CiudadData> ciudades() {
        return CondorService.ciudades();
    }

    @GetMapping("/rutas")
    public List<RutaData> rutas() {
        return CondorService.rutas();
    }

    @GetMapping("/vuelos")
    public List<VueloData> vuelos(@RequestParam String origen, @RequestParam String destino,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return CondorService.buscarVuelos(origen, destino, fecha);
    }

    /** Sin vuelos la respuesta va vacía y la página muestra «Vuelo no Disponible». */
    @GetMapping("/vuelos/mayor")
    public VueloData mayor(@RequestParam String origen, @RequestParam String destino,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return CondorService.vueloMayorValor(origen, destino, fecha);
    }

    @GetMapping("/vuelos/{id}/asientos")
    public List<AsientoData> asientos(@PathVariable int id) {
        return CondorService.asientos(id);
    }

    @GetMapping("/credito")
    public List<CuotaData> credito(@RequestParam BigDecimal monto, @RequestParam int cuotas) {
        return CondorService.simularCredito(monto, cuotas);
    }

    // ------------------------------------------------------------------ compras

    @GetMapping("/tasa")
    public TasaCambioData tasa(@RequestParam String moneda) {
        return CondorService.tasaCambio(moneda);
    }

    @PostMapping("/compras")
    public ResultadoCompra registrar(@RequestBody CompraRequest c, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        List<ItemCompra> detalle = c.detalle() == null ? List.of() : c.detalle().stream().map(i -> CondorService.item(i.idVuelo(), i.asientos())).toList();
        return CondorService.registrarCompra(sesion, c.pasajero(), c.email(), detalle, c.metodoPago(), c.cuotas(), c.claveIdempotencia(),
                c.moneda() == null ? "USD" : c.moneda());
    }

    @GetMapping("/compras")
    public List<CompraData> compras(@CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.compras(sesion);
    }

    @GetMapping("/compras/{id}/factura")
    public FacturaData factura(@PathVariable int id, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.factura(sesion, id);
    }

    @GetMapping("/compras/{id}/amortizacion")
    public List<CuotaData> amortizacion(@PathVariable int id, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.amortizacion(sesion, id);
    }

    // ------------------------------------------------------------------ mashup de pagos QR

    @GetMapping("/billeteras")
    public List<BilleteraData> billeteras(@CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.billeteras(sesion);
    }

    @GetMapping("/qr")
    public ValidacionQR validarQr(@RequestParam String token, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.validarQR(sesion, token);
    }

    @PostMapping("/qr/pagar")
    public ResultadoPagoQR pagarQr(@RequestBody PagoRequest pago, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.pagarQR(sesion, pago.billetera(), pago.token());
    }

    @GetMapping("/qr/pagos")
    public List<PagoQRData> pagos(@CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.pagosQR(sesion);
    }

    // ------------------------------------------------------------------ pago en efectivo (caja)

    @GetMapping("/efectivo/{codigo}")
    public CobroEfectivoData ordenEfectivo(@PathVariable String codigo, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.cobroEfectivo(sesion, codigo);
    }

    @PostMapping("/efectivo/pagar")
    public ResultadoPagoEfectivo pagarEfectivo(@RequestBody EfectivoRequest e, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.pagarEfectivo(sesion, e.codigo(), e.recibido());
    }

    // ------------------------------------------------------------------ conversor y registro

    @PostMapping("/moneda/convertir")
    public ConversionData convertir(@RequestBody ConversionRequest c, @CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.convertirMoneda(sesion, c.origen(), c.destino(), c.monto());
    }

    @GetMapping("/registro")
    public List<RegistroData> registro(@CookieValue(name = COOKIE, defaultValue = "") String sesion) {
        return CondorService.registro(sesion);
    }

    // ------------------------------------------------------------------ errores

    @ExceptionHandler(CondorException.class)
    public ResponseEntity<Map<String, String>> condor(CondorException e, HttpServletResponse response) {
        HttpStatus estado = e.isSesionVencida() ? HttpStatus.UNAUTHORIZED
                : e.getMessage() != null && e.getMessage().startsWith("No se pudo conectar") ? HttpStatus.BAD_GATEWAY : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(estado).header(HttpHeaders.CACHE_CONTROL, "no-store").body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, String>> parametros(Exception e) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", "La solicitud no es válida. Revisa los datos."));
    }
}
