package ec.edu.monster.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Utilidades JDBC compartidas por los repositorios: parámetros posicionales y lectura de fechas. */
final class Sql {

    private Sql() {
    }

    static PreparedStatement preparar(Connection conexion, String sql, Object... parametros) throws SQLException {
        PreparedStatement ps = conexion.prepareStatement(sql);
        asignar(ps, parametros);
        return ps;
    }

    static PreparedStatement prepararConClave(Connection conexion, String sql, Object... parametros) throws SQLException {
        PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        asignar(ps, parametros);
        return ps;
    }

    static int ejecutar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = preparar(conexion, sql, parametros)) {
            return ps.executeUpdate();
        }
    }

    /** Ejecuta un INSERT y devuelve la clave AUTO_INCREMENT generada. */
    static int insertar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = prepararConClave(conexion, sql, parametros)) {
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("MySQL no devolvió la clave generada.");
                }
                return claves.getInt(1);
            }
        }
    }

    private static void asignar(PreparedStatement ps, Object... parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            Object valor = parametros[i];
            int n = i + 1;
            switch (valor) {
                case null -> ps.setNull(n, Types.NULL);
                case LocalDateTime fecha -> ps.setObject(n, fecha);
                case LocalDate dia -> ps.setObject(n, dia);
                case BigDecimal numero -> ps.setBigDecimal(n, numero);
                case Integer entero -> ps.setInt(n, entero);
                default -> ps.setObject(n, valor);
            }
        }
    }

    static LocalDateTime fechaHora(ResultSet rs, String columna) throws SQLException {
        return rs.getObject(columna, LocalDateTime.class);
    }

    static LocalDate dia(ResultSet rs, String columna) throws SQLException {
        return rs.getObject(columna, LocalDate.class);
    }
}
