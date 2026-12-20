package ec.edu.monster.service;

import ec.edu.monster.model.TasaCambioData;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mashup de cambio de moneda: Aerolíneas Cóndor consulta la tasa en la API pública Frankfurter y la usa para cobrar.
 * La tasa la decide siempre el servidor (nunca el cliente) y se guarda 30 minutos para que el monto que ve el
 * viajero al pagar sea el mismo que se le cobra.
 */
public final class TasasCambio {

    public static final String DOLAR = "USD";
    public static final List<String> MONEDAS = List.of(DOLAR, "EUR", "PEN", "COP", "MXN", "BRL", "GBP", "CAD", "CHF", "JPY");
    private static final Duration VIGENCIA = Duration.ofMinutes(30);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private static final Map<String, Guardada> CACHE = new ConcurrentHashMap<>();

    private record Guardada(TasaCambioData tasa, Instant consultada) {
    }

    private TasasCambio() {
    }

    public static String normalizar(String moneda) {
        String codigo = moneda == null ? "" : moneda.strip().toUpperCase();
        if (codigo.isEmpty()) {
            return DOLAR; // clientes que no envían moneda pagan en dólares
        }
        if (!MONEDAS.contains(codigo)) {
            throw new NegocioException("La moneda debe ser una de: " + String.join(", ", MONEDAS) + ".");
        }
        return codigo;
    }

    public static TasaCambioData obtener(String moneda) {
        String codigo = normalizar(moneda);
        if (DOLAR.equals(codigo)) {
            return tasa(1, "Dólares", DOLAR, BigDecimal.ONE, LocalDate.now().toString());
        }
        Guardada guardada = CACHE.get(codigo);
        if (guardada != null && guardada.consultada().plus(VIGENCIA).isAfter(Instant.now())) {
            return guardada.tasa();
        }
        try {
            HttpRequest pedido = HttpRequest.newBuilder(URI.create("https://api.frankfurter.dev/v2/rates?base=USD&quotes=" + codigo))
                    .timeout(Duration.ofSeconds(15)).header("Accept", "application/json").GET().build();
            HttpResponse<String> respuesta = HTTP.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() != 200) {
                throw new IllegalStateException("HTTP " + respuesta.statusCode());
            }
            try (JsonReader lector = Json.createReader(new StringReader(respuesta.body()))) {
                JsonArray filas = lector.readArray();
                JsonObject fila = filas.getValuesAs(JsonObject.class).stream()
                        .filter(f -> codigo.equals(f.getString("quote", ""))).findFirst()
                        .orElseThrow(() -> new IllegalStateException("sin tasa"));
                BigDecimal valor = fila.getJsonNumber("rate").bigDecimalValue().setScale(6, RoundingMode.HALF_UP);
                if (valor.signum() <= 0) {
                    throw new IllegalStateException("tasa no positiva");
                }
                TasaCambioData t = tasa(1, "Tasa de Frankfurter", codigo, valor, fila.getString("date", LocalDate.now().toString()));
                CACHE.put(codigo, new Guardada(t, Instant.now()));
                return t;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NegocioException("Se interrumpió la consulta de la tasa de cambio de " + codigo + ".");
        } catch (Exception e) {
            throw new NegocioException("No se pudo consultar la tasa de cambio de " + codigo + ". Inténtalo de nuevo o paga en dólares.");
        }
    }

    /** Convierte un importe en dólares a la moneda con la tasa dada, redondeado a centavos. */
    public static BigDecimal convertir(BigDecimal dolares, BigDecimal tasa) {
        return dolares.multiply(tasa).setScale(2, RoundingMode.HALF_UP);
    }

    private static TasaCambioData tasa(int codigo, String mensaje, String moneda, BigDecimal valor, String fecha) {
        TasaCambioData t = new TasaCambioData();
        t.setCodigo(codigo);
        t.setMensaje(mensaje);
        t.setMoneda(moneda);
        t.setTasa(valor);
        t.setFecha(fecha);
        return t;
    }
}
