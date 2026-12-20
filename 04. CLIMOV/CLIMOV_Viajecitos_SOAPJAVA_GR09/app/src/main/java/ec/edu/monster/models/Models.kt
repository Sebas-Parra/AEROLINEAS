package ec.edu.monster.models

import java.math.BigDecimal

// Datos que devuelven WSLogin, WSVuelos y WSCompras de Aerolíneas Cóndor. Fechas en texto ISO.

data class SesionData(val codigo: Int, val mensaje: String, val sesion: String?, val usuario: String?, val nombre: String?, val email: String?)

data class CiudadData(val codigo: String, val nombre: String, val pais: String, val aeropuerto: String, val latitud: Double, val longitud: Double)

data class RutaData(val origen: String, val destino: String, val distanciaKm: Double, val minutosVuelo: Int, val valorDesde: BigDecimal, val proximaSalida: String)

data class VueloData(
    val idVuelo: Int, val numeroVuelo: String, val ciudadOrigen: String, val ciudadDestino: String,
    val valor: BigDecimal, val horaSalida: String, val capacidad: Int, val disponibles: Int
)

data class AsientoData(val asiento: String, val estado: String)

data class ResultadoCompra(
    val codigo: Int, val mensaje: String, val idCompra: Int?, val estado: String?, val total: BigDecimal?, val numeroFactura: String?,
    val tokenQR: String?, val expiraQR: String?, val moneda: String?, val tasaCambio: BigDecimal?, val totalMoneda: BigDecimal?,
    val codigoEfectivo: String? = null
)

data class TasaCambioData(val codigo: Int, val mensaje: String, val moneda: String, val tasa: BigDecimal, val fecha: String)

data class CompraData(
    val idCompra: Int, val fecha: String, val pasajero: String, val vuelos: String, val metodoPago: String, val estado: String,
    val total: BigDecimal, val numeroFactura: String?, val tokenQR: String?, val moneda: String, val totalMoneda: BigDecimal,
    val codigoEfectivo: String? = null
)

data class DetalleFactura(
    val numeroVuelo: String, val ciudadOrigen: String, val ciudadDestino: String, val horaSalida: String, val asientos: String,
    val cantidad: Int, val precioUnitario: BigDecimal, val subtotal: BigDecimal
)

data class FacturaData(
    val numero: String, val idCompra: Int, val fecha: String, val estado: String, val metodoPago: String, val pasajero: String, val email: String,
    val subtotal: BigDecimal, val iva: BigDecimal, val total: BigDecimal, val detalle: List<DetalleFactura>,
    val moneda: String, val tasaCambio: BigDecimal, val totalMoneda: BigDecimal
)

data class CuotaData(val numero: Int, val capital: BigDecimal, val interes: BigDecimal, val valorCuota: BigDecimal, val saldo: BigDecimal, val vencimiento: String, val estado: String)

data class BilleteraData(val numero: String, val saldo: BigDecimal)

data class ValidacionQR(
    val codigo: Int, val mensaje: String, val token: String?, val estado: String?, val beneficiario: String?, val concepto: String?,
    val importe: BigDecimal?, val expira: String?, val moneda: String?, val importeMoneda: BigDecimal?
)

data class ResultadoPagoQR(
    val codigo: Int, val mensaje: String, val referencia: String?, val fecha: String?, val billetera: String?, val beneficiario: String?,
    val importe: BigDecimal?, val moneda: String?, val importeMoneda: BigDecimal?
)

/** Orden de pago en efectivo (EF-XXXXXXXX). Estado: PENDIENTE, PAGADO o EXPIRADO; importeMoneda es lo que se cobra en caja. */
data class CobroEfectivoData(val codigoPago: String, val estado: String, val idCompra: Int, val pasajero: String, val vuelos: String,
                             val importe: BigDecimal, val moneda: String, val tasaCambio: BigDecimal, val importeMoneda: BigDecimal,
                             val expira: String, val mensaje: String)

/** Comprobante del pago en caja: recibido y vuelto en la moneda de la compra. */
data class ResultadoPagoEfectivo(val mensaje: String, val referencia: String, val fecha: String, val idCompra: Int, val numeroFactura: String,
                                 val importe: BigDecimal, val moneda: String, val importeMoneda: BigDecimal, val recibido: BigDecimal,
                                 val vuelto: BigDecimal)

/** Conversión del conversor de moneda, guardada por Aerolíneas Cóndor: 1 monedaOrigen = tasa monedaDestino. */
data class ConversionData(val idConversion: Int, val fecha: String, val monedaOrigen: String, val monedaDestino: String,
                          val monto: BigDecimal, val tasa: BigDecimal, val resultado: BigDecimal)

/** Línea del registro: compra (CONTADO, CREDITO o QR), PAGO QR o CONVERSION, con la moneda y la tasa usadas. */
data class RegistroData(val fecha: String, val tipo: String, val referencia: String, val detalle: String, val importeUsd: BigDecimal?,
                        val moneda: String, val tasaCambio: BigDecimal?, val importeMoneda: BigDecimal?, val estado: String)

data class PagoQRData(val referencia: String, val fecha: String, val billetera: String, val concepto: String, val importe: BigDecimal)
