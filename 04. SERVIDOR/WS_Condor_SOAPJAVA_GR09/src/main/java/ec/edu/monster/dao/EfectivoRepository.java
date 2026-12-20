package ec.edu.monster.dao;

import ec.edu.monster.db.AccesoDB;
import ec.edu.monster.model.CobroEfectivoData;
import ec.edu.monster.model.ResultadoPagoEfectivo;
import ec.edu.monster.service.Fechas;
import ec.edu.monster.service.NegocioException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Pago en efectivo en la caja de Viajecitos SA. Al comprar con EFECTIVO la compra queda PENDIENTE con una orden de pago
 * (EF-XXXXXXXX) que reserva los asientos 24 horas. El cajero busca la orden, cobra en la moneda de la compra y Cóndor
 * confirma la compra, emite la factura y calcula el vuelto, todo en una transacción. Cada orden se cobra una sola vez.
 */
public class EfectivoRepository {

    /** Sin 0/O ni 1/I/L para que el código se dicte y se escriba sin confusiones. */
    private static final String LETRAS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final Pattern CODIGO = Pattern.compile("EF-[" + LETRAS + "]{8}");
    private static final SecureRandom AZAR = new SecureRandom();

    private record Orden(int idCompra, String estado, LocalDateTime expira, String pasajero, BigDecimal total, String moneda,
            BigDecimal tasa, BigDecimal totalMoneda) {

        String estadoActual(LocalDateTime ahora) {
            if ("CONFIRMADA".equals(estado)) {
                return "PAGADO";
            }
            return "PENDIENTE".equals(estado) && expira.isAfter(ahora) ? "PENDIENTE" : "EXPIRADO";
        }
    }

    static String nuevoCodigo() {
        StringBuilder sb = new StringBuilder("EF-");
        for (int i = 0; i < 8; i++) {
            sb.append(LETRAS.charAt(AZAR.nextInt(LETRAS.length())));
        }
        return sb.toString();
    }

    /** Acepta el código con o sin "EF-", en minúsculas y con espacios. Null si no tiene la forma de una orden. */
    public static String normalizar(String texto) {
        String c = texto == null ? "" : texto.strip().toUpperCase(Locale.ROOT).replace(" ", "");
        if (!c.startsWith("EF-")) {
            c = "EF-" + c;
        }
        return CODIGO.matcher(c).matches() ? c : null;
    }

    public CobroEfectivoData buscar(String texto) throws SQLException {
        CobroEfectivoData d = new CobroEfectivoData();
        String codigo = normalizar(texto);
        if (codigo == null) {
            d.setCodigo(-1);
            d.setMensaje("El código de la orden tiene la forma EF-XXXXXXXX.");
            return d;
        }
        try (Connection cn = AccesoDB.getConnection()) {
            Orden o = orden(cn, codigo, false);
            if (o == null) {
                d.setCodigo(-1);
                d.setMensaje("No existe una orden de pago en efectivo con el código " + codigo + ".");
                return d;
            }
            String estado = o.estadoActual(Fechas.ahora());
            d.setCodigo(1);
            d.setMensaje(switch (estado) {
                case "PAGADO" -> "Esta orden ya fue pagada.";
                case "EXPIRADO" -> "La orden venció y los asientos se liberaron.";
                default -> "Orden pendiente de pago.";
            });
            d.setCodigoPago(codigo);
            d.setEstado(estado);
            d.setIdCompra(o.idCompra());
            d.setPasajero(o.pasajero());
            d.setVuelos(vuelos(cn, o.idCompra()));
            d.setImporte(o.total());
            d.setMoneda(o.moneda());
            d.setTasaCambio(o.tasa());
            d.setImporteMoneda(o.totalMoneda());
            d.setExpira(Fechas.texto(o.expira()));
            return d;
        }
    }

    /** Registra el pago en caja: valida el monto recibido, confirma la compra, emite la factura y devuelve el vuelto. */
    public ResultadoPagoEfectivo pagar(int idCajero, String texto, BigDecimal recibido) throws SQLException {
        String codigo = normalizar(texto);
        if (codigo == null) {
            throw new NegocioException("El código de la orden tiene la forma EF-XXXXXXXX.");
        }
        if (recibido == null || recibido.signum() <= 0) {
            throw new NegocioException("Escribe el monto que entregó el cliente.");
        }
        BigDecimal efectivo = recibido.setScale(2, RoundingMode.HALF_UP);
        try (Connection cn = AccesoDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                Orden o = orden(cn, codigo, true);
                if (o == null) {
                    throw new NegocioException("No existe una orden de pago en efectivo con el código " + codigo + ".");
                }
                LocalDateTime ahora = Fechas.ahora();
                switch (o.estadoActual(ahora)) {
                    case "PAGADO" -> throw new NegocioException("Esta orden ya fue pagada.");
                    case "EXPIRADO" -> throw new NegocioException("La orden venció y los asientos se liberaron. El cliente debe comprar de nuevo.");
                    default -> { }
                }
                if (efectivo.compareTo(o.totalMoneda()) < 0) {
                    throw new NegocioException(String.format(Locale.US, "El monto recibido no alcanza: faltan %,.2f %s.",
                            o.totalMoneda().subtract(efectivo), o.moneda()));
                }
                BigDecimal vuelto = efectivo.subtract(o.totalMoneda());
                String referencia = "EF-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT).substring(0, 20);
                Sql.ejecutar(cn, """
                        INSERT INTO PAGOS_EFECTIVO (ID_COMPRA, REFERENCIA, ID_CAJERO, IMPORTE, MONEDA, IMPORTE_MONEDA, RECIBIDO, VUELTO, FECHA)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, o.idCompra(), referencia, idCajero, o.total(), o.moneda(), o.totalMoneda(), efectivo, vuelto, ahora);
                Sql.ejecutar(cn, "UPDATE COMPRAS SET ESTADO = 'CONFIRMADA' WHERE ID_COMPRA = ?", o.idCompra());
                String factura = ComprasRepository.emitirFactura(cn, o.idCompra(), ahora);
                cn.commit();

                ResultadoPagoEfectivo r = new ResultadoPagoEfectivo();
                r.setCodigo(1);
                r.setMensaje("Pago en efectivo registrado. Se emitió la factura " + factura + ".");
                r.setReferencia(referencia);
                r.setFecha(Fechas.texto(ahora));
                r.setIdCompra(o.idCompra());
                r.setNumeroFactura(factura);
                r.setImporte(o.total());
                r.setMoneda(o.moneda());
                r.setImporteMoneda(o.totalMoneda());
                r.setRecibido(efectivo);
                r.setVuelto(vuelto);
                return r;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    private static Orden orden(Connection cn, String codigo, boolean bloquear) throws SQLException {
        String sql = """
                SELECT c.ID_COMPRA, c.ESTADO, e.EXPIRA, c.PASAJERO, c.TOTAL, c.MONEDA, c.TASA_CAMBIO, c.TOTAL_MONEDA
                FROM COBROS_EFECTIVO e JOIN COMPRAS c ON c.ID_COMPRA = e.ID_COMPRA
                WHERE e.CODIGO = ?
                """ + (bloquear ? " FOR UPDATE" : "");
        try (PreparedStatement ps = Sql.preparar(cn, sql, codigo); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            return new Orden(rs.getInt("ID_COMPRA"), rs.getString("ESTADO"), Sql.fechaHora(rs, "EXPIRA"), rs.getString("PASAJERO"),
                    rs.getBigDecimal("TOTAL"), rs.getString("MONEDA"), rs.getBigDecimal("TASA_CAMBIO"), rs.getBigDecimal("TOTAL_MONEDA"));
        }
    }

    private static String vuelos(Connection cn, int idCompra) throws SQLException {
        String sql = """
                SELECT v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, GROUP_CONCAT(b.ASIENTO ORDER BY b.ASIENTO SEPARATOR ',') AS ASIENTOS
                FROM BOLETOS b JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO
                WHERE b.ID_COMPRA = ?
                GROUP BY v.ID_VUELO, v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA
                ORDER BY v.HORA_SALIDA
                """;
        StringBuilder sb = new StringBuilder();
        try (PreparedStatement ps = Sql.preparar(cn, sql, idCompra); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                if (!sb.isEmpty()) {
                    sb.append("; ");
                }
                sb.append(rs.getString(1)).append(' ').append(rs.getString(2)).append('-').append(rs.getString(3))
                        .append(" (").append(rs.getString(4)).append(')');
            }
        }
        return sb.isEmpty() ? "Asientos liberados" : sb.toString();
    }
}
