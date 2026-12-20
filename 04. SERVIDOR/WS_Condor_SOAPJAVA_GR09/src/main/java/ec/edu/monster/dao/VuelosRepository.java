package ec.edu.monster.dao;

import ec.edu.monster.db.AccesoDB;
import ec.edu.monster.model.AsientoData;
import ec.edu.monster.model.CiudadData;
import ec.edu.monster.model.RutaData;
import ec.edu.monster.model.VueloData;
import ec.edu.monster.service.Fechas;
import ec.edu.monster.service.NegocioException;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Vuelos, asientos, ciudades y rutas de Aerolíneas Cóndor. */
public class VuelosRepository {

    static final String LETRAS_ASIENTO = "ABCDEF";

    /** Boletos que ocupan asiento: compras confirmadas o cobros QR u órdenes en efectivo que aún no vencen. */
    static final String BOLETOS_VIGENTES = """
            SELECT b.ID_VUELO, b.ASIENTO, c.ESTADO
            FROM BOLETOS b
            JOIN COMPRAS c ON c.ID_COMPRA = b.ID_COMPRA
            LEFT JOIN COBROS_QR q ON q.ID_COMPRA = c.ID_COMPRA
            LEFT JOIN COBROS_EFECTIVO e ON e.ID_COMPRA = c.ID_COMPRA
            WHERE c.ESTADO = 'CONFIRMADA' OR (c.ESTADO = 'PENDIENTE' AND COALESCE(q.EXPIRA, e.EXPIRA) > ?)
            """;

    /** Programa el itinerario diario desde hoy durante 60 días (procedimiento idempotente). */
    public void programarVuelos() throws SQLException {
        try (Connection cn = AccesoDB.getConnection(); CallableStatement cs = cn.prepareCall("{CALL SP_PROGRAMAR_VUELOS(?, ?)}")) {
            cs.setObject(1, LocalDate.now());
            cs.setInt(2, 60);
            cs.execute();
        }
    }

    /** Vuelos de la ruta en esa fecha que todavía no han salido, del más temprano al más tarde. */
    public List<VueloData> buscar(String origen, String destino, LocalDate fecha) throws SQLException {
        LocalDateTime ahora = LocalDateTime.now();
        String sql = """
                SELECT v.ID_VUELO, v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.VALOR, v.HORA_SALIDA, v.CAPACIDAD,
                       v.CAPACIDAD - (SELECT COUNT(*) FROM (%s) o WHERE o.ID_VUELO = v.ID_VUELO) AS DISPONIBLES
                FROM VUELOS v
                WHERE v.CIUDAD_ORIGEN = ? AND v.CIUDAD_DESTINO = ?
                  AND v.HORA_SALIDA >= ? AND v.HORA_SALIDA < ? AND v.HORA_SALIDA > ?
                ORDER BY v.HORA_SALIDA
                """.formatted(BOLETOS_VIGENTES);
        List<VueloData> vuelos = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection();
             PreparedStatement ps = Sql.preparar(cn, sql, ahora, origen, destino, fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay(), ahora);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                VueloData v = new VueloData();
                v.setIdVuelo(rs.getInt("ID_VUELO"));
                v.setNumeroVuelo(rs.getString("NUMERO_VUELO"));
                v.setCiudadOrigen(rs.getString("CIUDAD_ORIGEN"));
                v.setCiudadDestino(rs.getString("CIUDAD_DESTINO"));
                v.setValor(rs.getBigDecimal("VALOR"));
                v.setHoraSalida(Fechas.texto(Sql.fechaHora(rs, "HORA_SALIDA")));
                v.setCapacidad(rs.getInt("CAPACIDAD"));
                v.setDisponibles(rs.getInt("DISPONIBLES"));
                vuelos.add(v);
            }
        }
        return vuelos;
    }

    /** Mapa de asientos del vuelo: filas 1..n con letras A-F. */
    public List<AsientoData> asientos(int idVuelo) throws SQLException {
        try (Connection cn = AccesoDB.getConnection()) {
            int capacidad;
            try (PreparedStatement ps = Sql.preparar(cn, "SELECT CAPACIDAD FROM VUELOS WHERE ID_VUELO = ?", idVuelo); ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NegocioException("El vuelo no existe.");
                }
                capacidad = rs.getInt(1);
            }
            Map<String, String> ocupados = new HashMap<>();
            String sql = "SELECT o.ASIENTO, o.ESTADO FROM (" + BOLETOS_VIGENTES + ") o WHERE o.ID_VUELO = ?";
            try (PreparedStatement ps = Sql.preparar(cn, sql, LocalDateTime.now(), idVuelo); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ocupados.put(rs.getString(1), "CONFIRMADA".equals(rs.getString(2)) ? "OCUPADO" : "PENDIENTE");
                }
            }
            List<AsientoData> lista = new ArrayList<>(capacidad);
            for (int i = 0; i < capacidad; i++) {
                AsientoData a = new AsientoData();
                a.setAsiento((i / LETRAS_ASIENTO.length() + 1) + String.valueOf(LETRAS_ASIENTO.charAt(i % LETRAS_ASIENTO.length())));
                a.setEstado(ocupados.getOrDefault(a.getAsiento(), "DISPONIBLE"));
                lista.add(a);
            }
            return lista;
        }
    }

    public List<CiudadData> ciudades() throws SQLException {
        List<CiudadData> ciudades = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection();
             PreparedStatement ps = Sql.preparar(cn, "SELECT CODIGO, NOMBRE, PAIS, AEROPUERTO, LATITUD, LONGITUD FROM CIUDADES ORDER BY NOMBRE");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CiudadData c = new CiudadData();
                c.setCodigo(rs.getString("CODIGO"));
                c.setNombre(rs.getString("NOMBRE"));
                c.setPais(rs.getString("PAIS"));
                c.setAeropuerto(rs.getString("AEROPUERTO"));
                c.setLatitud(rs.getDouble("LATITUD"));
                c.setLongitud(rs.getDouble("LONGITUD"));
                ciudades.add(c);
            }
        }
        return ciudades;
    }

    /** Rutas con vuelos futuros, con distancia ortodrómica y tiempo estimado de vuelo (mashup: mapa). */
    public List<RutaData> rutas() throws SQLException {
        Map<String, CiudadData> ciudades = new LinkedHashMap<>();
        for (CiudadData c : ciudades()) {
            ciudades.put(c.getCodigo(), c);
        }
        String sql = """
                SELECT CIUDAD_ORIGEN, CIUDAD_DESTINO, MIN(VALOR) AS DESDE, MIN(HORA_SALIDA) AS PROXIMA FROM VUELOS
                WHERE HORA_SALIDA > ? GROUP BY CIUDAD_ORIGEN, CIUDAD_DESTINO ORDER BY CIUDAD_ORIGEN, CIUDAD_DESTINO
                """;
        List<RutaData> rutas = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection(); PreparedStatement ps = Sql.preparar(cn, sql, LocalDateTime.now()); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String origen = rs.getString(1);
                String destino = rs.getString(2);
                double km = distanciaKm(ciudades.get(origen), ciudades.get(destino));
                RutaData r = new RutaData();
                r.setOrigen(origen);
                r.setDestino(destino);
                r.setDistanciaKm(Math.round(km));
                r.setMinutosVuelo((int) Math.round(km / 820 * 60 + 25)); // crucero a 820 km/h más despegue y aterrizaje
                r.setValorDesde(rs.getBigDecimal(3));
                r.setProximaSalida(Fechas.texto(Sql.fechaHora(rs, "PROXIMA")));
                rutas.add(r);
            }
        }
        return rutas;
    }

    static double distanciaKm(CiudadData a, CiudadData b) {
        double lat1 = Math.toRadians(a.getLatitud()), lat2 = Math.toRadians(b.getLatitud());
        double h = Math.pow(Math.sin((lat2 - lat1) / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(Math.toRadians(b.getLongitud() - a.getLongitud()) / 2), 2);
        return 2 * 6371 * Math.asin(Math.sqrt(h));
    }
}
