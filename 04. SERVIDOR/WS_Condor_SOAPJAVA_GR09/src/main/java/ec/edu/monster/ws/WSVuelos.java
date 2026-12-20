package ec.edu.monster.ws;

import ec.edu.monster.model.AsientoData;
import ec.edu.monster.model.CiudadData;
import ec.edu.monster.model.RutaData;
import ec.edu.monster.model.VueloData;
import ec.edu.monster.service.VuelosService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import java.util.List;

/**
 * Servicio SOAP de Aerolíneas Cóndor que recibe la ciudad origen, la ciudad destino y la fecha,
 * y devuelve los vuelos que coinciden. También publica el vuelo de mayor valor, los asientos y,
 * para el mashup del mapa, las ciudades y rutas.
 */
@WebService(serviceName = "WSVuelos")
public class WSVuelos {

    private final VuelosService service = new VuelosService();

    @WebMethod(operationName = "buscarVuelos")
    @WebResult(name = "vuelo")
    public List<VueloData> buscarVuelos(@WebParam(name = "ciudadOrigen") String ciudadOrigen,
            @WebParam(name = "ciudadDestino") String ciudadDestino, @WebParam(name = "fecha") String fecha) {
        return Errores.soap("buscarVuelos", () -> service.buscarVuelos(ciudadOrigen, ciudadDestino, fecha));
    }

    /** Vuelo de mayor valor de la búsqueda. Sin respuesta (nulo) cuando no hay vuelos: «Vuelo no Disponible». */
    @WebMethod(operationName = "getVueloMayorValor")
    @WebResult(name = "vuelo")
    public VueloData getVueloMayorValor(@WebParam(name = "ciudadOrigen") String ciudadOrigen,
            @WebParam(name = "ciudadDestino") String ciudadDestino, @WebParam(name = "fecha") String fecha) {
        return Errores.soap("getVueloMayorValor", () -> service.vueloMayorValor(ciudadOrigen, ciudadDestino, fecha));
    }

    @WebMethod(operationName = "getAsientos")
    @WebResult(name = "asiento")
    public List<AsientoData> getAsientos(@WebParam(name = "idVuelo") int idVuelo) {
        return Errores.soap("getAsientos", () -> service.asientos(idVuelo));
    }

    @WebMethod(operationName = "getCiudades")
    @WebResult(name = "ciudad")
    public List<CiudadData> getCiudades() {
        return Errores.soap("getCiudades", service::ciudades);
    }

    @WebMethod(operationName = "getRutas")
    @WebResult(name = "ruta")
    public List<RutaData> getRutas() {
        return Errores.soap("getRutas", service::rutas);
    }
}
