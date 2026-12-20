package ec.edu.monster.dao;

import ec.edu.monster.db.AccesoDB;
import ec.edu.monster.model.CompraData;
import ec.edu.monster.model.CuotaData;
import ec.edu.monster.model.DetalleFactura;
import ec.edu.monster.model.FacturaData;
import ec.edu.monster.model.ResultadoCompra;
import ec.edu.monster.service.Fechas;
import ec.edu.monster.service.NegocioException;
import ec.edu.monster.service.TasasCambio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** Compras, boletos, facturas y créditos de Aerolíneas Cóndor. */
public class ComprasRepository {

    public static final BigDecimal TASA_IVA = new BigDecimal("0.15");
    public static final BigDecimal TASA_MENSUAL = new BigDecimal("0.01"); // 12 % anual
    public static final int MINUTOS_RESERVA_QR = 10;
    public static final int HORAS_RESERVA_EFECTIVO = 24;

    /**
     * Registra la compra en una transacción: bloquea los vuelos, valida los asientos, guarda boletos y, según el
     * método de pago, emite la factura, genera la amortización o crea el cobro QR o la orden de pago en efectivo que
     * reservan los asientos.
     */
    public ResultadoCompra registrar(int idUsuario, String pasajero, String email, Map<Integer, List<String>> asientosPorVuelo,
            String metodo, int cuotas, String clave, String moneda, BigDecimal tasa) throws SQLException {
        LocalDateTime ahora = Fechas.ahora();
        try (Connection cn = AccesoDB.getConnection()) {
            cn.setAutoCommit(false);
            try {
                ResultadoCompra anterior = compraPorClave(cn, idUsuario, clave);
                if (anterior != null) {
                    cn.rollback();
                    return anterior;
                }
                BigDecimal subtotal = BigDecimal.ZERO;
                Map<Integer, BigDecimal> valores = new HashMap<>();
                for (Map.Entry<Integer, List<String>> e : new TreeMap<>(asientosPorVuelo).entrySet()) { // orden fijo: evita bloqueos cruzados
                    BigDecimal valor = bloquearVuelo(cn, e.getKey(), e.getValue(), ahora);
                    valores.put(e.getKey(), valor);
                    subtotal = subtotal.add(valor.multiply(BigDecimal.valueOf(e.getValue().size())));
                }
                BigDecimal iva = subtotal.multiply(TASA_IVA).setScale(2, RoundingMode.HALF_UP);
                BigDecimal total = subtotal.add(iva);
                String estado = "QR".equals(metodo) || "EFECTIVO".equals(metodo) ? "PENDIENTE" : "CONFIRMADA";

                int idCompra = Sql.insertar(cn, """
                        INSERT INTO COMPRAS (ID_USUARIO, PASAJERO, EMAIL, METODO_PAGO, ESTADO, SUBTOTAL, IVA, TOTAL, FECHA, CLAVE, MONEDA, TASA_CAMBIO)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, idUsuario, pasajero, email, metodo, estado, subtotal, iva, total, ahora, clave, moneda, tasa);

                for (Map.Entry<Integer, List<String>> e : asientosPorVuelo.entrySet()) {
                    for (String asiento : e.getValue()) {
                        Sql.ejecutar(cn, "INSERT INTO BOLETOS (ID_COMPRA, ID_VUELO, ASIENTO, VALOR) VALUES (?, ?, ?, ?)",
                                idCompra, e.getKey(), asiento, valores.get(e.getKey()));
                    }
                }

                ResultadoCompra r = new ResultadoCompra();
                r.setCodigo(1);
                r.setIdCompra(idCompra);
                r.setEstado(estado);
                r.setTotal(total);
                r.setMoneda(moneda);
                r.setTasaCambio(tasa);
                r.setTotalMoneda(TasasCambio.convertir(total, tasa));
                if ("QR".equals(metodo)) {
                    LocalDateTime expira = ahora.plusMinutes(MINUTOS_RESERVA_QR);
                    r.setTokenQR(UUID.randomUUID().toString());
                    r.setExpiraQR(Fechas.texto(expira));
                    r.setMensaje("Asientos reservados por " + MINUTOS_RESERVA_QR + " minutos. Paga el código QR para confirmar la compra.");
                    Sql.ejecutar(cn, "INSERT INTO COBROS_QR (ID_COMPRA, TOKEN, EXPIRA) VALUES (?, ?, ?)", idCompra, r.getTokenQR(), expira);
                } else if ("EFECTIVO".equals(metodo)) {
                    LocalDateTime expira = ahora.plusHours(HORAS_RESERVA_EFECTIVO);
                    r.setCodigoEfectivo(EfectivoRepository.nuevoCodigo());
                    r.setExpiraQR(Fechas.texto(expira));
                    r.setMensaje("Asientos reservados por " + HORAS_RESERVA_EFECTIVO + " horas. Paga la orden " + r.getCodigoEfectivo()
                            + " en la caja de Viajecitos SA para confirmar la compra.");
                    Sql.ejecutar(cn, "INSERT INTO COBROS_EFECTIVO (ID_COMPRA, CODIGO, EXPIRA) VALUES (?, ?, ?)", idCompra, r.getCodigoEfectivo(), expira);
                } else {
                    if ("CREDITO".equals(metodo)) {
                        for (CuotaData c : calcularAmortizacion(total, cuotas, ahora.toLocalDate())) {
                            Sql.ejecutar(cn, """
                                    INSERT INTO AMORTIZACION (ID_COMPRA, NUMERO, CAPITAL, INTERES, VALOR_CUOTA, SALDO, VENCIMIENTO)
                                    VALUES (?, ?, ?, ?, ?, ?, ?)
                                    """, idCompra, c.getNumero(), c.getCapital(), c.getInteres(), c.getValorCuota(), c.getSaldo(),
                                    LocalDate.parse(c.getVencimiento()));
                        }
                    }
                    r.setNumeroFactura(emitirFactura(cn, idCompra, ahora));
                    r.setMensaje("Compra registrada. Se emitió la factura " + r.getNumeroFactura());
                }
                cn.commit();
                return r;
            } catch (SQLIntegrityConstraintViolationException duplicado) {
                cn.rollback();
                // Dos solicitudes simultáneas con la misma clave: se devuelve la compra que ganó.
                ResultadoCompra ganadora = compraPorClave(cn, idUsuario, clave);
                if (ganadora != null) {
                    return ganadora;
                }
                throw new NegocioException("Uno de los asientos acaba de ser vendido. Elige otro.");
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Bloquea el vuelo, libera reservas QR o en efectivo vencidas y comprueba los asientos. Devuelve el valor del boleto. */
    private BigDecimal bloquearVuelo(Connection cn, int idVuelo, List<String> asientos, LocalDateTime ahora) throws SQLException {
        BigDecimal valor;
        int capacidad;
        try (PreparedStatement ps = Sql.preparar(cn, "SELECT VALOR, CAPACIDAD, HORA_SALIDA FROM VUELOS WHERE ID_VUELO = ? FOR UPDATE", idVuelo);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new NegocioException("El vuelo no existe.");
            }
            valor = rs.getBigDecimal("VALOR");
            capacidad = rs.getInt("CAPACIDAD");
            if (!Sql.fechaHora(rs, "HORA_SALIDA").isAfter(ahora)) {
                throw new NegocioException("El vuelo ya salió. Busca otra fecha.");
            }
        }
        Set<String> validos = new HashSet<>();
        for (int fila = 1; fila <= capacidad / VuelosRepository.LETRAS_ASIENTO.length(); fila++) {
            for (char letra : VuelosRepository.LETRAS_ASIENTO.toCharArray()) {
                validos.add(fila + String.valueOf(letra));
            }
        }
        for (String a : asientos) {
            if (!validos.contains(a)) {
                throw new NegocioException("El asiento " + a + " no existe en este vuelo.");
            }
        }
        // Las reservas vencidas (QR o efectivo) de este vuelo pasan a EXPIRADA y sus boletos se liberan.
        Sql.ejecutar(cn, """
                UPDATE COMPRAS c LEFT JOIN COBROS_QR q ON q.ID_COMPRA = c.ID_COMPRA LEFT JOIN COBROS_EFECTIVO e ON e.ID_COMPRA = c.ID_COMPRA
                SET c.ESTADO = 'EXPIRADA'
                WHERE c.ESTADO = 'PENDIENTE' AND COALESCE(q.EXPIRA, e.EXPIRA) <= ?
                  AND EXISTS (SELECT 1 FROM BOLETOS b WHERE b.ID_COMPRA = c.ID_COMPRA AND b.ID_VUELO = ?)
                """, ahora, idVuelo);
        Sql.ejecutar(cn, "DELETE b FROM BOLETOS b JOIN COMPRAS c ON c.ID_COMPRA = b.ID_COMPRA WHERE c.ESTADO = 'EXPIRADA' AND b.ID_VUELO = ?", idVuelo);

        for (String a : asientos) {
            try (PreparedStatement ps = Sql.preparar(cn, "SELECT 1 FROM BOLETOS WHERE ID_VUELO = ? AND ASIENTO = ?", idVuelo, a); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new NegocioException("El asiento " + a + " ya no está disponible. Elige otro.");
                }
            }
        }
        return valor;
    }

    private ResultadoCompra compraPorClave(Connection cn, int idUsuario, String clave) throws SQLException {
        String sql = """
                SELECT c.ID_COMPRA, c.ESTADO, c.TOTAL, f.NUMERO, q.TOKEN, COALESCE(q.EXPIRA, e.EXPIRA) AS EXPIRA, e.CODIGO,
                       c.MONEDA, c.TASA_CAMBIO, c.TOTAL_MONEDA
                FROM COMPRAS c LEFT JOIN FACTURAS f ON f.ID_COMPRA = c.ID_COMPRA LEFT JOIN COBROS_QR q ON q.ID_COMPRA = c.ID_COMPRA
                LEFT JOIN COBROS_EFECTIVO e ON e.ID_COMPRA = c.ID_COMPRA
                WHERE c.ID_USUARIO = ? AND c.CLAVE = ?
                """;
        try (PreparedStatement ps = Sql.preparar(cn, sql, idUsuario, clave); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            ResultadoCompra r = new ResultadoCompra();
            r.setCodigo(1);
            r.setMensaje("Esta compra ya estaba registrada.");
            r.setIdCompra(rs.getInt("ID_COMPRA"));
            r.setEstado(rs.getString("ESTADO"));
            r.setTotal(rs.getBigDecimal("TOTAL"));
            r.setNumeroFactura(rs.getString("NUMERO"));
            r.setTokenQR(rs.getString("TOKEN"));
            r.setCodigoEfectivo(rs.getString("CODIGO"));
            r.setExpiraQR(Fechas.texto(Sql.fechaHora(rs, "EXPIRA")));
            r.setMoneda(rs.getString("MONEDA"));
            r.setTasaCambio(rs.getBigDecimal("TASA_CAMBIO"));
            r.setTotalMoneda(rs.getBigDecimal("TOTAL_MONEDA"));
            return r;
        }
    }

    /** Inserta la factura y escribe su número FAC-AAAAMMDD-00000 en la misma transacción. */
    static String emitirFactura(Connection cn, int idCompra, LocalDateTime fecha) throws SQLException {
        int id = Sql.insertar(cn, "INSERT INTO FACTURAS (ID_COMPRA, FECHA) VALUES (?, ?)", idCompra, fecha);
        String numero = "FAC-" + fecha.format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + String.format("%05d", id);
        Sql.ejecutar(cn, "UPDATE FACTURAS SET NUMERO = ? WHERE ID_FACTURA = ?", numero, id);
        return numero;
    }

    /** Sistema francés (cuota fija). La última cuota absorbe el redondeo para que el saldo termine en cero. */
    public static List<CuotaData> calcularAmortizacion(BigDecimal monto, int cuotas, LocalDate desde) {
        double factor = Math.pow(1 + TASA_MENSUAL.doubleValue(), -cuotas);
        BigDecimal cuotaFija = monto.multiply(TASA_MENSUAL).divide(BigDecimal.valueOf(1 - factor), 2, RoundingMode.HALF_UP);
        BigDecimal saldo = monto;
        List<CuotaData> tabla = new ArrayList<>(cuotas);
        for (int n = 1; n <= cuotas; n++) {
            BigDecimal interes = saldo.multiply(TASA_MENSUAL).setScale(2, RoundingMode.HALF_UP);
            BigDecimal capital = n == cuotas ? saldo : cuotaFija.subtract(interes);
            saldo = saldo.subtract(capital);
            CuotaData c = new CuotaData();
            c.setNumero(n);
            c.setCapital(capital);
            c.setInteres(interes);
            c.setValorCuota(capital.add(interes));
            c.setSaldo(saldo);
            c.setVencimiento(Fechas.texto(desde.plusMonths(n)));
            c.setEstado("PENDIENTE");
            tabla.add(c);
        }
        return tabla;
    }

    // ------------------------------------------------------------------ consultas

    public List<CompraData> compras(int idUsuario) throws SQLException {
        LocalDateTime ahora = LocalDateTime.now();
        String sql = """
                SELECT c.ID_COMPRA, c.FECHA, c.PASAJERO, c.METODO_PAGO,
                       CASE WHEN c.ESTADO = 'PENDIENTE' AND COALESCE(q.EXPIRA, e.EXPIRA) <= ? THEN 'EXPIRADA' ELSE c.ESTADO END AS ESTADO_ACTUAL,
                       c.TOTAL, f.NUMERO, CASE WHEN c.ESTADO = 'PENDIENTE' AND q.EXPIRA > ? THEN q.TOKEN END AS TOKEN_VIGENTE,
                       CASE WHEN c.ESTADO = 'PENDIENTE' AND e.EXPIRA > ? THEN e.CODIGO END AS CODIGO_VIGENTE,
                       c.MONEDA, c.TOTAL_MONEDA
                FROM COMPRAS c
                LEFT JOIN FACTURAS f ON f.ID_COMPRA = c.ID_COMPRA
                LEFT JOIN COBROS_QR q ON q.ID_COMPRA = c.ID_COMPRA
                LEFT JOIN COBROS_EFECTIVO e ON e.ID_COMPRA = c.ID_COMPRA
                WHERE c.ID_USUARIO = ? ORDER BY c.ID_COMPRA DESC
                """;
        String sqlVuelos = """
                SELECT b.ID_COMPRA, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, COUNT(*) AS N
                FROM BOLETOS b JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO JOIN COMPRAS c ON c.ID_COMPRA = b.ID_COMPRA
                WHERE c.ID_USUARIO = ?
                GROUP BY b.ID_COMPRA, v.ID_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA
                ORDER BY v.HORA_SALIDA
                """;
        List<CompraData> compras = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection()) {
            Map<Integer, StringBuilder> vuelos = new HashMap<>();
            try (PreparedStatement ps = Sql.preparar(cn, sqlVuelos, idUsuario); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    StringBuilder texto = vuelos.computeIfAbsent(rs.getInt(1), k -> new StringBuilder());
                    if (!texto.isEmpty()) {
                        texto.append(", ");
                    }
                    texto.append(rs.getString(2)).append('-').append(rs.getString(3)).append(" (").append(rs.getInt(4)).append(')');
                }
            }
            try (PreparedStatement ps = Sql.preparar(cn, sql, ahora, ahora, ahora, idUsuario); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CompraData c = new CompraData();
                    c.setIdCompra(rs.getInt("ID_COMPRA"));
                    c.setFecha(Fechas.texto(Sql.fechaHora(rs, "FECHA")));
                    c.setPasajero(rs.getString("PASAJERO"));
                    StringBuilder texto = vuelos.get(c.getIdCompra());
                    c.setVuelos(texto == null ? "Asientos liberados" : texto.toString());
                    c.setMetodoPago(rs.getString("METODO_PAGO"));
                    c.setEstado(rs.getString("ESTADO_ACTUAL"));
                    c.setTotal(rs.getBigDecimal("TOTAL"));
                    c.setNumeroFactura(rs.getString("NUMERO"));
                    c.setTokenQR(rs.getString("TOKEN_VIGENTE"));
                    c.setCodigoEfectivo(rs.getString("CODIGO_VIGENTE"));
                    c.setMoneda(rs.getString("MONEDA"));
                    c.setTotalMoneda(rs.getBigDecimal("TOTAL_MONEDA"));
                    compras.add(c);
                }
            }
        }
        return compras;
    }

    public FacturaData factura(int idUsuario, int idCompra) throws SQLException {
        String sql = """
                SELECT f.NUMERO, c.ID_COMPRA, f.FECHA, f.ESTADO, c.METODO_PAGO, c.PASAJERO, c.EMAIL, c.SUBTOTAL, c.IVA, c.TOTAL,
                       c.MONEDA, c.TASA_CAMBIO, c.TOTAL_MONEDA
                FROM FACTURAS f JOIN COMPRAS c ON c.ID_COMPRA = f.ID_COMPRA
                WHERE c.ID_COMPRA = ? AND c.ID_USUARIO = ?
                """;
        String sqlDetalle = """
                SELECT v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA,
                       GROUP_CONCAT(b.ASIENTO ORDER BY LENGTH(b.ASIENTO), b.ASIENTO SEPARATOR ', ') AS ASIENTOS,
                       COUNT(*) AS CANTIDAD, b.VALOR, SUM(b.VALOR) AS SUBTOTAL
                FROM BOLETOS b JOIN VUELOS v ON v.ID_VUELO = b.ID_VUELO
                WHERE b.ID_COMPRA = ?
                GROUP BY v.ID_VUELO, v.NUMERO_VUELO, v.CIUDAD_ORIGEN, v.CIUDAD_DESTINO, v.HORA_SALIDA, b.VALOR
                ORDER BY v.HORA_SALIDA
                """;
        try (Connection cn = AccesoDB.getConnection()) {
            FacturaData f = new FacturaData();
            try (PreparedStatement ps = Sql.preparar(cn, sql, idCompra, idUsuario); ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                f.setNumero(rs.getString("NUMERO"));
                f.setIdCompra(rs.getInt("ID_COMPRA"));
                f.setFecha(Fechas.texto(Sql.fechaHora(rs, "FECHA")));
                f.setEstado(rs.getString("ESTADO"));
                f.setMetodoPago(rs.getString("METODO_PAGO"));
                f.setPasajero(rs.getString("PASAJERO"));
                f.setEmail(rs.getString("EMAIL"));
                f.setSubtotal(rs.getBigDecimal("SUBTOTAL"));
                f.setIva(rs.getBigDecimal("IVA"));
                f.setTotal(rs.getBigDecimal("TOTAL"));
                f.setMoneda(rs.getString("MONEDA"));
                f.setTasaCambio(rs.getBigDecimal("TASA_CAMBIO"));
                f.setTotalMoneda(rs.getBigDecimal("TOTAL_MONEDA"));
            }
            try (PreparedStatement ps = Sql.preparar(cn, sqlDetalle, idCompra); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetalleFactura d = new DetalleFactura();
                    d.setNumeroVuelo(rs.getString("NUMERO_VUELO"));
                    d.setCiudadOrigen(rs.getString("CIUDAD_ORIGEN"));
                    d.setCiudadDestino(rs.getString("CIUDAD_DESTINO"));
                    d.setHoraSalida(Fechas.texto(Sql.fechaHora(rs, "HORA_SALIDA")));
                    d.setAsientos(rs.getString("ASIENTOS"));
                    d.setCantidad(rs.getInt("CANTIDAD"));
                    d.setPrecioUnitario(rs.getBigDecimal("VALOR"));
                    d.setSubtotal(rs.getBigDecimal("SUBTOTAL"));
                    f.getDetalle().add(d);
                }
            }
            return f;
        }
    }

    public List<CuotaData> amortizacion(int idUsuario, int idCompra) throws SQLException {
        String sql = """
                SELECT a.NUMERO, a.CAPITAL, a.INTERES, a.VALOR_CUOTA, a.SALDO, a.VENCIMIENTO, a.ESTADO
                FROM AMORTIZACION a JOIN COMPRAS c ON c.ID_COMPRA = a.ID_COMPRA
                WHERE a.ID_COMPRA = ? AND c.ID_USUARIO = ? ORDER BY a.NUMERO
                """;
        List<CuotaData> cuotas = new ArrayList<>();
        try (Connection cn = AccesoDB.getConnection(); PreparedStatement ps = Sql.preparar(cn, sql, idCompra, idUsuario); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CuotaData c = new CuotaData();
                c.setNumero(rs.getInt("NUMERO"));
                c.setCapital(rs.getBigDecimal("CAPITAL"));
                c.setInteres(rs.getBigDecimal("INTERES"));
                c.setValorCuota(rs.getBigDecimal("VALOR_CUOTA"));
                c.setSaldo(rs.getBigDecimal("SALDO"));
                c.setVencimiento(Fechas.texto(Sql.dia(rs, "VENCIMIENTO")));
                c.setEstado(rs.getString("ESTADO"));
                cuotas.add(c);
            }
        }
        return cuotas;
    }
}
