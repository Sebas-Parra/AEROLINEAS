package ec.edu.monster.service;

import ec.edu.monster.dao.VuelosRepository;
import ec.edu.monster.model.AsientoData;
import ec.edu.monster.model.CiudadData;
import ec.edu.monster.model.RutaData;
import ec.edu.monster.model.VueloData;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Búsqueda de vuelos, vuelo de mayor valor, asientos, ciudades y rutas. */
public class VuelosService {

    private final VuelosRepository repository = new VuelosRepository();

    public List<VueloData> buscarVuelos(String ciudadOrigen, String ciudadDestino, String fecha) throws SQLException {
        return repository.buscar(codigo(ciudadOrigen), codigo(ciudadDestino), Fechas.dia(fecha, "fecha"));
    }

    /** Vuelo más caro de la búsqueda, o null si no hay vuelos (el cliente muestra «Vuelo no Disponible»). */
    public VueloData vueloMayorValor(String ciudadOrigen, String ciudadDestino, String fecha) throws SQLException {
        return buscarVuelos(ciudadOrigen, ciudadDestino, fecha).stream().max(Comparator.comparing(VueloData::getValor)).orElse(null);
    }

    public List<AsientoData> asientos(int idVuelo) throws SQLException {
        return repository.asientos(idVuelo);
    }

    public List<CiudadData> ciudades() throws SQLException {
        return repository.ciudades();
    }

    public List<RutaData> rutas() throws SQLException {
        return repository.rutas();
    }

    private static String codigo(String ciudad) {
        String c = ciudad == null ? "" : ciudad.strip().toUpperCase(Locale.ROOT);
        if (!c.matches("[A-Z]{3}")) {
            throw new NegocioException("El código de ciudad debe tener 3 letras, por ejemplo UIO.");
        }
        return c;
    }
}
