package ec.edu.monster.services

import ec.edu.monster.models.AsientoData
import ec.edu.monster.models.BilleteraData
import ec.edu.monster.models.CiudadData
import ec.edu.monster.models.CobroEfectivoData
import ec.edu.monster.models.CompraData
import ec.edu.monster.models.ConversionData
import ec.edu.monster.models.CuotaData
import ec.edu.monster.models.DetalleFactura
import ec.edu.monster.models.FacturaData
import ec.edu.monster.models.PagoQRData
import ec.edu.monster.models.RegistroData
import ec.edu.monster.models.ResultadoCompra
import ec.edu.monster.models.ResultadoPagoEfectivo
import ec.edu.monster.models.ResultadoPagoQR
import ec.edu.monster.models.RutaData
import ec.edu.monster.models.SesionData
import ec.edu.monster.models.TasaCambioData
import ec.edu.monster.models.ValidacionQR
import ec.edu.monster.models.VueloData
import ec.edu.monster.services.SoapCliente.Parametro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.ksoap2.serialization.SoapObject
import java.math.BigDecimal
import java.time.LocalDate

/** Operaciones de WSLogin, WSVuelos y WSCompras. Todas se ejecutan fuera del hilo principal. */
object CondorService {

    private suspend fun llamar(servicio: String, operacion: String, vararg p: Parametro): SoapObject =
        withContext(Dispatchers.IO) { SoapCliente.llamar(Sesion.servidor, servicio, operacion, *p) }

    private fun p(nombre: String, valor: Any?) = Parametro(nombre, valor)

    // ------------------------------------------------------------------ WSLogin

    suspend fun login(usuario: String, clave: String): SesionData {
        val s = llamar("WSLogin", "login", p("usuario", usuario), p("clave", clave)).hijo("sesion")
            ?: throw CondorException("Respuesta vacía de WSLogin.")
        return SesionData(s.entero("codigo"), s.cadena("mensaje"), s.texto("sesion"), s.texto("usuario"), s.texto("nombre"), s.texto("email"))
    }

    suspend fun logout(sesion: String) {
        llamar("WSLogin", "logout", p("sesion", sesion))
    }

    // ------------------------------------------------------------------ WSVuelos

    private fun vuelo(v: SoapObject) = VueloData(
        v.entero("idVuelo"), v.cadena("numeroVuelo"), v.cadena("ciudadOrigen"), v.cadena("ciudadDestino"),
        v.decimal("valor"), v.cadena("horaSalida"), v.entero("capacidad"), v.entero("disponibles")
    )

    suspend fun buscarVuelos(origen: String, destino: String, fecha: LocalDate): List<VueloData> =
        llamar("WSVuelos", "buscarVuelos", p("ciudadOrigen", origen), p("ciudadDestino", destino), p("fecha", fecha)).hijos("vuelo").map(::vuelo)

    /** null cuando no hay vuelos: la pantalla muestra «Vuelo no Disponible». */
    suspend fun vueloMayorValor(origen: String, destino: String, fecha: LocalDate): VueloData? =
        llamar("WSVuelos", "getVueloMayorValor", p("ciudadOrigen", origen), p("ciudadDestino", destino), p("fecha", fecha)).hijo("vuelo")?.let(::vuelo)

    suspend fun asientos(idVuelo: Int): List<AsientoData> =
        llamar("WSVuelos", "getAsientos", p("idVuelo", idVuelo)).hijos("asiento").map { AsientoData(it.cadena("asiento"), it.cadena("estado")) }

    suspend fun ciudades(): List<CiudadData> =
        llamar("WSVuelos", "getCiudades").hijos("ciudad").map {
            CiudadData(it.cadena("codigo"), it.cadena("nombre"), it.cadena("pais"), it.cadena("aeropuerto"),
                it.cadena("latitud").toDoubleOrNull() ?: 0.0, it.cadena("longitud").toDoubleOrNull() ?: 0.0)
        }

    suspend fun rutas(): List<RutaData> =
        llamar("WSVuelos", "getRutas").hijos("ruta").map {
            RutaData(it.cadena("origen"), it.cadena("destino"), it.cadena("distanciaKm").toDoubleOrNull() ?: 0.0, it.entero("minutosVuelo"),
                it.decimal("valorDesde"), it.cadena("proximaSalida"))
        }

    // ------------------------------------------------------------------ WSCompras

    suspend fun registrarCompra(
        sesion: String, pasajero: String, email: String, idVuelo: Int, asientos: String,
        metodoPago: String, cuotas: Int, clave: String, moneda: String
    ): ResultadoCompra {
        val detalle = listOf(SoapCliente.objeto("detalle", "idVuelo" to idVuelo, "asientos" to asientos))
        val r = llamar("WSCompras", "registrarCompra", p("sesion", sesion), p("pasajero", pasajero), p("email", email), p("detalle", detalle),
            p("metodoPago", metodoPago), p("cuotas", cuotas), p("claveIdempotencia", clave), p("moneda", moneda)).hijo("resultado")
            ?: throw CondorException("Respuesta vacía de WSCompras.")
        return ResultadoCompra(r.entero("codigo"), r.cadena("mensaje"), r.texto("idCompra")?.toIntOrNull(), r.texto("estado"), r.decimalONulo("total"),
            r.texto("numeroFactura"), r.texto("tokenQR"), r.texto("expiraQR"), r.texto("moneda"), r.decimalONulo("tasaCambio"), r.decimalONulo("totalMoneda"),
            r.texto("codigoEfectivo"))
    }

    /** Tasa con la que Aerolíneas Cóndor cobra en otra moneda (1 USD = tasa). */
    suspend fun tasaCambio(moneda: String): TasaCambioData {
        val t = llamar("WSCompras", "getTasaCambio", p("moneda", moneda)).hijo("tasa") ?: throw CondorException("Respuesta vacía de WSCompras.")
        if (t.entero("codigo") != 1) throw CondorException(t.cadena("mensaje"))
        return TasaCambioData(1, t.cadena("mensaje"), t.cadena("moneda"), t.decimal("tasa"), t.cadena("fecha"))
    }

    private fun cuota(c: SoapObject) = CuotaData(c.entero("numero"), c.decimal("capital"), c.decimal("interes"), c.decimal("valorCuota"),
        c.decimal("saldo"), c.cadena("vencimiento"), c.cadena("estado"))

    suspend fun simularCredito(monto: BigDecimal, cuotas: Int): List<CuotaData> =
        llamar("WSCompras", "simularCredito", p("monto", monto.toPlainString()), p("cuotas", cuotas)).hijos("cuota").map(::cuota)

    suspend fun compras(sesion: String): List<CompraData> =
        llamar("WSCompras", "getCompras", p("sesion", sesion)).hijos("compra").map {
            CompraData(it.entero("idCompra"), it.cadena("fecha"), it.cadena("pasajero"), it.cadena("vuelos"), it.cadena("metodoPago"), it.cadena("estado"),
                it.decimal("total"), it.texto("numeroFactura"), it.texto("tokenQR"), it.texto("moneda") ?: "USD", it.decimalONulo("totalMoneda") ?: it.decimal("total"),
                it.texto("codigoEfectivo"))
        }

    suspend fun factura(sesion: String, idCompra: Int): FacturaData? {
        val f = llamar("WSCompras", "getFactura", p("sesion", sesion), p("idCompra", idCompra)).hijo("factura") ?: return null
        val detalle = f.hijos("detalle").map {
            DetalleFactura(it.cadena("numeroVuelo"), it.cadena("ciudadOrigen"), it.cadena("ciudadDestino"), it.cadena("horaSalida"), it.cadena("asientos"),
                it.entero("cantidad"), it.decimal("precioUnitario"), it.decimal("subtotal"))
        }
        return FacturaData(f.cadena("numero"), f.entero("idCompra"), f.cadena("fecha"), f.cadena("estado"), f.cadena("metodoPago"), f.cadena("pasajero"),
            f.cadena("email"), f.decimal("subtotal"), f.decimal("iva"), f.decimal("total"), detalle, f.texto("moneda") ?: "USD",
            f.decimalONulo("tasaCambio") ?: BigDecimal.ONE, f.decimalONulo("totalMoneda") ?: f.decimal("total"))
    }

    suspend fun amortizacion(sesion: String, idCompra: Int): List<CuotaData> =
        llamar("WSCompras", "getAmortizacion", p("sesion", sesion), p("idCompra", idCompra)).hijos("cuota").map(::cuota)

    // ------------------------------------------------------------------ mashup de pagos QR

    suspend fun billeteras(sesion: String): List<BilleteraData> =
        llamar("WSCompras", "getBilleteras", p("sesion", sesion)).hijos("billetera").map { BilleteraData(it.cadena("numero"), it.decimal("saldo")) }

    suspend fun validarQR(sesion: String, token: String): ValidacionQR {
        val v = llamar("WSCompras", "validarQR", p("sesion", sesion), p("token", token)).hijo("validacion") ?: throw CondorException("Respuesta vacía de WSCompras.")
        return ValidacionQR(v.entero("codigo"), v.cadena("mensaje"), v.texto("token"), v.texto("estado"), v.texto("beneficiario"), v.texto("concepto"),
            v.decimalONulo("importe"), v.texto("expira"), v.texto("moneda"), v.decimalONulo("importeMoneda"))
    }

    suspend fun pagarQR(sesion: String, billetera: String, token: String): ResultadoPagoQR {
        val r = llamar("WSCompras", "pagarQR", p("sesion", sesion), p("billetera", billetera), p("token", token)).hijo("pago") ?: throw CondorException("Respuesta vacía de WSCompras.")
        return ResultadoPagoQR(r.entero("codigo"), r.cadena("mensaje"), r.texto("referencia"), r.texto("fecha"), r.texto("billetera"), r.texto("beneficiario"),
            r.decimalONulo("importe"), r.texto("moneda"), r.decimalONulo("importeMoneda"))
    }

    suspend fun pagosQR(sesion: String): List<PagoQRData> =
        llamar("WSCompras", "getPagosQR", p("sesion", sesion)).hijos("pago").map {
            PagoQRData(it.cadena("referencia"), it.cadena("fecha"), it.cadena("billetera"), it.cadena("concepto"), it.decimal("importe"))
        }

    /** Caja: orden de pago en efectivo por su código. */
    suspend fun cobroEfectivo(sesion: String, codigo: String): CobroEfectivoData {
        val o = llamar("WSCompras", "getCobroEfectivo", p("sesion", sesion), p("codigo", codigo)).hijo("cobro")
            ?: throw CondorException("Aerolíneas Cóndor no devolvió la orden.")
        if (o.entero("codigo") != 1) throw CondorException(o.cadena("mensaje"))
        return CobroEfectivoData(o.cadena("codigoPago"), o.cadena("estado"), o.entero("idCompra"), o.cadena("pasajero"), o.cadena("vuelos"),
            o.decimal("importe"), o.cadena("moneda"), o.decimal("tasaCambio"), o.decimal("importeMoneda"), o.cadena("expira"), o.cadena("mensaje"))
    }

    /** Caja: cobra la orden con el monto recibido; devuelve el vuelto y la factura. */
    suspend fun pagarEfectivo(sesion: String, codigo: String, recibido: BigDecimal): ResultadoPagoEfectivo {
        val r = llamar("WSCompras", "pagarEfectivo", p("sesion", sesion), p("codigo", codigo), p("recibido", recibido.toPlainString())).hijo("pago")
            ?: throw CondorException("Aerolíneas Cóndor no devolvió el comprobante.")
        if (r.entero("codigo") != 1) throw CondorException(r.cadena("mensaje"))
        return ResultadoPagoEfectivo(r.cadena("mensaje"), r.cadena("referencia"), r.cadena("fecha"), r.entero("idCompra"), r.cadena("numeroFactura"),
            r.decimal("importe"), r.cadena("moneda"), r.decimal("importeMoneda"), r.decimal("recibido"), r.decimal("vuelto"))
    }

    /** Conversor de moneda: convierte Aerolíneas Cóndor (Frankfurter) y guarda la conversión en el registro. */
    suspend fun convertirMoneda(sesion: String, origen: String, destino: String, monto: BigDecimal): ConversionData {
        val c = llamar("WSCompras", "convertirMoneda", p("sesion", sesion), p("monedaOrigen", origen), p("monedaDestino", destino),
            p("monto", monto.toPlainString())).hijo("conversion") ?: throw CondorException("Aerolíneas Cóndor no devolvió la conversión.")
        if (c.entero("codigo") != 1) throw CondorException(c.cadena("mensaje"))
        return ConversionData(c.entero("idConversion"), c.cadena("fecha"), c.cadena("monedaOrigen"), c.cadena("monedaDestino"),
            c.decimal("monto"), c.decimal("tasa"), c.decimal("resultado"))
    }

    /** Registro (log) de actividad: compras, pagos QR y conversiones, del más reciente al más antiguo. */
    suspend fun registro(sesion: String): List<RegistroData> =
        llamar("WSCompras", "getRegistro", p("sesion", sesion)).hijos("registro").map {
            RegistroData(it.cadena("fecha"), it.cadena("tipo"), it.cadena("referencia"), it.cadena("detalle"), it.decimalONulo("importeUsd"),
                it.cadena("moneda"), it.decimalONulo("tasaCambio"), it.decimalONulo("importeMoneda"), it.cadena("estado"))
        }
}
