package ec.edu.monster.dao;

import ec.edu.monster.db.AccesoDB;
import ec.edu.monster.model.BilleteraData;
import ec.edu.monster.model.PagoQRData;
import ec.edu.monster.model.ResultadoPagoQR;
import ec.edu.monster.model.ValidacionQR;
import ec.edu.monster.service.Fechas;
import ec.edu.monster.service.NegocioException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** Mashup de pagos con código QR: billeteras en dólares, validación y cobro de los códigos. */
public class MashupRepository {

    public static final String PREFIJO_QR = "CONDOR|PAY|";
    private static final String BENEFICIARIO = "Aerolíneas Cóndor";
    private static final Pattern UUID_VALIDO = Pattern.compile("\\A[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\z");

    /** Total en dólares (lo que se debita de la billetera) y su equivalente en la moneda elegida al comprar. */
    private record Cobro(int idCompra, BigDecimal total, LocalDateTime expira, String estado, String moneda, BigDecimal totalMoneda) {

        String motivo() {
            return switch (estado) {
                case "PAGADO" -> "Este código QR ya fue pagado";
                case "EXPIRADO" -> "Código QR expirado";
                default -> null;
            };
        }
    }

    public List<BilleteraData> billeteras(int idUsuario) throws SQLException {
        List<BilleteraData> lista = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection();
             PreparedStatement ps = Sql.preparar(cn, "SELECT NUMERO, SALDO FROM BILLETERAS WHERE ID_USUARIO = ? ORDER BY NUMERO", idUsuario);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BilleteraData b = new BilleteraData();
                b.setNumero(rs.getString(1));
                b.setSaldo(rs.getBigDecimal(2));
                lista.add(b);
            }
        }
        return lista;
    }

    public ValidacionQR validar(String contenido) throws SQLException {
        ValidacionQR v = new ValidacionQR();
        String token = normalizarToken(contenido);
        if (token == null) {
            v.setCodigo(-1);
            v.setMensaje("Este código QR no es de Aerolíneas Cóndor");
            return v;
        }
        v.setToken(token);
        try (Connection cn = AccesoDB.getConnection()) {
            Cobro cobro = buscarCobro(cn, token, false);
            if (cobro == null) {
                v.setCodigo(-1);
                v.setMensaje("Código QR no encontrado");
                return v;
            }
            v.setCodigo(cobro.motivo() == null ? 1 : -1);
            v.setMensaje(cobro.motivo() == null ? "Código QR válido" : cobro.motivo());
            v.setEstado(cobro.estado());
            v.setBeneficiario(BENEFICIARIO);
            v.setConcepto("Compra #" + cobro.idCompra());
            v.setImporte(cobro.total());
            v.setExpira(Fechas.texto(cobro.expira()));
            v.setMoneda(cobro.moneda());
            v.setImporteMoneda(cobro.totalMoneda());
            return v;
        }
    }

    /** Debita la billetera, confirma la compra y emite la factura en una sola transacción. Cada QR se cobra una vez. */
    public ResultadoPagoQR pagar(int idUsuario, String billetera, String contenido) throws SQLException {
        String token = normalizarToken(contenido);
        if (token == null) {
            throw new NegocioException("Este código QR no es de Aerolíneas Cóndor");
        }
        String numero = billetera == null ? "" : billetera.strip();
        try (Connection cn = AccesoDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                Cobro cobro = buscarCobro(cn, token, true);
                if (cobro == null) {
                    throw new NegocioException("Código QR no encontrado");
                }
                if (cobro.motivo() != null) {
                    throw new NegocioException(cobro.motivo());
                }
                BigDecimal saldo;
                try (PreparedStatement ps = Sql.preparar(cn, "SELECT SALDO FROM BILLETERAS WHERE NUMERO = ? AND ID_USUARIO = ? FOR UPDATE", numero, idUsuario);
                     ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new NegocioException("La billetera no existe o no es tuya.");
                    }
                    saldo = rs.getBigDecimal(1);
                }
                if (saldo.compareTo(cobro.total()) < 0) {
                    throw new NegocioException("Saldo insuficiente en la billetera " + numero + ".");
                }
                LocalDateTime ahora = Fechas.ahora();
                String referencia = "CN-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
                Sql.ejecutar(cn, "UPDATE BILLETERAS SET SALDO = SALDO - ? WHERE NUMERO = ?", cobro.total(), numero);
                Sql.ejecutar(cn, "INSERT INTO PAGOS_QR (ID_COMPRA, REFERENCIA, BILLETERA, IMPORTE, FECHA) VALUES (?, ?, ?, ?, ?)",
                        cobro.idCompra(), referencia, numero, cobro.total(), ahora);
                Sql.ejecutar(cn, "UPDATE COMPRAS SET ESTADO = 'CONFIRMADA' WHERE ID_COMPRA = ?", cobro.idCompra());
                ComprasRepository.emitirFactura(cn, cobro.idCompra(), ahora);
                cn.commit();

                ResultadoPagoQR r = new ResultadoPagoQR();
                r.setCodigo(1);
                r.setMensaje("Pago realizado correctamente");
                r.setReferencia(referencia);
                r.setFecha(Fechas.texto(ahora));
                r.setBilletera(numero);
                r.setBeneficiario(BENEFICIARIO);
                r.setImporte(cobro.total());
                r.setMoneda(cobro.moneda());
                r.setImporteMoneda(cobro.totalMoneda());
                return r;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public List<PagoQRData> pagos(int idUsuario) throws SQLException {
        String sql = """
                SELECT p.REFERENCIA, p.FECHA, p.BILLETERA, p.ID_COMPRA, p.IMPORTE FROM PAGOS_QR p
                JOIN BILLETERAS b ON b.NUMERO = p.BILLETERA WHERE b.ID_USUARIO = ? ORDER BY p.FECHA DESC, p.ID_COMPRA DESC
                """;
        List<PagoQRData> lista = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection(); PreparedStatement ps = Sql.preparar(cn, sql, idUsuario); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                PagoQRData p = new PagoQRData();
                p.setReferencia(rs.getString("REFERENCIA"));
                p.setFecha(Fechas.texto(Sql.fechaHora(rs, "FECHA")));
                p.setBilletera(rs.getString("BILLETERA"));
                p.setConcepto("Compra #" + rs.getInt("ID_COMPRA"));
                p.setImporte(rs.getBigDecimal("IMPORTE"));
                lista.add(p);
            }
        }
        return lista;
    }

    /** Acepta CONDOR|PAY|token, un enlace con ?token= o el token solo. Null si no es un UUID. */
    public static String normalizarToken(String contenido) {
        String texto = contenido == null ? "" : contenido.strip();
        if (texto.regionMatches(true, 0, PREFIJO_QR, 0, PREFIJO_QR.length())) {
            texto = texto.substring(PREFIJO_QR.length());
        } else if (texto.contains("token=")) {
            texto = java.net.URLDecoder.decode(texto.substring(texto.indexOf("token=") + 6).split("[&#]")[0], java.nio.charset.StandardCharsets.UTF_8);
        }
        texto = texto.strip().toLowerCase(Locale.ROOT);
        return UUID_VALIDO.matcher(texto).matches() ? texto : null;
    }

    private Cobro buscarCobro(Connection cn, String token, boolean bloquear) throws SQLException {
        String sql = "SELECT c.ID_COMPRA, c.TOTAL, q.EXPIRA, c.ESTADO, c.MONEDA, c.TOTAL_MONEDA FROM COBROS_QR q "
                + "JOIN COMPRAS c ON c.ID_COMPRA = q.ID_COMPRA WHERE q.TOKEN = ?" + (bloquear ? " FOR UPDATE" : "");
        try (PreparedStatement ps = Sql.preparar(cn, sql, token); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            LocalDateTime expira = Sql.fechaHora(rs, "EXPIRA");
            String estado = switch (rs.getString("ESTADO")) {
                case "CONFIRMADA" -> "PAGADO";
                case "EXPIRADA" -> "EXPIRADO";
                default -> expira.isAfter(LocalDateTime.now()) ? "PENDIENTE" : "EXPIRADO";
            };
            return new Cobro(rs.getInt("ID_COMPRA"), rs.getBigDecimal("TOTAL"), expira, estado, rs.getString("MONEDA"), rs.getBigDecimal("TOTAL_MONEDA"));
        }
    }
}
