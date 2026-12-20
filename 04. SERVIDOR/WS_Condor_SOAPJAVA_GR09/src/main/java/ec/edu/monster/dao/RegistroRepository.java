package ec.edu.monster.dao;

import ec.edu.monster.db.AccesoDB;
import ec.edu.monster.model.ConversionData;
import ec.edu.monster.model.RegistroData;
import ec.edu.monster.service.Fechas;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Registro de actividad del viajero: los pagos en efectivo cobrados en caja, las conversiones del conversor de moneda (tabla CONVERSIONES) y el historial
 * unificado de compras, pagos QR y conversiones, cada uno con la moneda y la tasa que se usaron.
 */
public class RegistroRepository {

    /** Máximo de líneas que devuelve el registro, de la más reciente a la más antigua. */
    public static final int MAXIMO = 300;

    public ConversionData convertir(int idUsuario, String origen, String destino, BigDecimal monto, BigDecimal tasa,
            BigDecimal resultado) throws SQLException {
        LocalDateTime ahora = Fechas.ahora();
        int id;
        try (Connection cn = AccesoDB.getConnection()) {
            id = Sql.insertar(cn, """
                    INSERT INTO CONVERSIONES (ID_USUARIO, FECHA, MONEDA_ORIGEN, MONEDA_DESTINO, MONTO, TASA, RESULTADO)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, idUsuario, ahora, origen, destino, monto, tasa, resultado);
        }
        ConversionData c = new ConversionData();
        c.setCodigo(1);
        c.setMensaje("Conversión registrada");
        c.setIdConversion(id);
        c.setFecha(Fechas.texto(ahora));
        c.setMonedaOrigen(origen);
        c.setMonedaDestino(destino);
        c.setMonto(monto);
        c.setTasa(tasa);
        c.setResultado(resultado);
        return c;
    }

    public List<RegistroData> registro(int idUsuario) throws SQLException {
        String sql = """
                SELECT c.FECHA AS FECHA, CONCAT('COMPRA ', c.METODO_PAGO) AS TIPO,
                       COALESCE((SELECT MAX(f.NUMERO) FROM FACTURAS f WHERE f.ID_COMPRA = c.ID_COMPRA), CONCAT('Compra #', c.ID_COMPRA)) AS REFERENCIA,
                       CONCAT(c.PASAJERO, ' - ', (SELECT COUNT(*) FROM BOLETOS b WHERE b.ID_COMPRA = c.ID_COMPRA), ' boleto(s)') AS DETALLE,
                       c.TOTAL AS IMPORTE_USD, c.MONEDA AS MONEDA, c.TASA_CAMBIO AS TASA, c.TOTAL_MONEDA AS IMPORTE_MONEDA,
                       c.ESTADO AS ESTADO
                FROM COMPRAS c
                WHERE c.ID_USUARIO = ?
                UNION ALL
                SELECT p.FECHA, 'PAGO QR', p.REFERENCIA,
                       CONCAT('Billetera ', p.BILLETERA, ' - compra #', p.ID_COMPRA),
                       p.IMPORTE, c.MONEDA, c.TASA_CAMBIO, ROUND(p.IMPORTE * c.TASA_CAMBIO, 2), 'PAGADO'
                FROM PAGOS_QR p JOIN BILLETERAS b ON b.NUMERO = p.BILLETERA JOIN COMPRAS c ON c.ID_COMPRA = p.ID_COMPRA
                WHERE b.ID_USUARIO = ?
                UNION ALL
                SELECT e.FECHA, 'PAGO EFECTIVO', e.REFERENCIA,
                       CONCAT('Caja - compra #', e.ID_COMPRA, ' - recibido ', e.RECIBIDO, ' ', e.MONEDA, ', vuelto ', e.VUELTO, ' ', e.MONEDA),
                       e.IMPORTE, e.MONEDA, c.TASA_CAMBIO, e.IMPORTE_MONEDA, 'PAGADO'
                FROM PAGOS_EFECTIVO e JOIN COMPRAS c ON c.ID_COMPRA = e.ID_COMPRA
                WHERE c.ID_USUARIO = ? OR e.ID_CAJERO = ?
                UNION ALL
                SELECT v.FECHA, 'CONVERSION', CONCAT('CNV-', LPAD(v.ID_CONVERSION, 6, '0')),
                       CONCAT(v.MONTO, ' ', v.MONEDA_ORIGEN, ' = ', v.RESULTADO, ' ', v.MONEDA_DESTINO),
                       CASE WHEN v.MONEDA_ORIGEN = 'USD' THEN v.MONTO WHEN v.MONEDA_DESTINO = 'USD' THEN v.RESULTADO END,
                       v.MONEDA_DESTINO, v.TASA, v.RESULTADO, 'REGISTRADA'
                FROM CONVERSIONES v
                WHERE v.ID_USUARIO = ?
                ORDER BY FECHA DESC
                LIMIT %d
                """.formatted(MAXIMO);
        List<RegistroData> lista = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection();
                PreparedStatement ps = Sql.preparar(cn, sql, idUsuario, idUsuario, idUsuario, idUsuario, idUsuario);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RegistroData r = new RegistroData();
                r.setFecha(Fechas.texto(Sql.fechaHora(rs, "FECHA")));
                r.setTipo(rs.getString("TIPO"));
                r.setReferencia(rs.getString("REFERENCIA"));
                r.setDetalle(rs.getString("DETALLE"));
                r.setImporteUsd(rs.getBigDecimal("IMPORTE_USD"));
                r.setMoneda(rs.getString("MONEDA"));
                r.setTasaCambio(rs.getBigDecimal("TASA"));
                r.setImporteMoneda(rs.getBigDecimal("IMPORTE_MONEDA"));
                r.setEstado(rs.getString("ESTADO"));
                lista.add(r);
            }
        }
        return lista;
    }
}
