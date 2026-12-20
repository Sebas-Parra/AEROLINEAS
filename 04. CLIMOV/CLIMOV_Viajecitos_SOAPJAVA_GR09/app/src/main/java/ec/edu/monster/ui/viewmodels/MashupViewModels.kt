package ec.edu.monster.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import ec.edu.monster.models.BilleteraData
import ec.edu.monster.models.CiudadData
import ec.edu.monster.models.CobroEfectivoData
import ec.edu.monster.models.PagoQRData
import ec.edu.monster.models.RegistroData
import ec.edu.monster.models.ResultadoPagoEfectivo
import ec.edu.monster.models.ResultadoPagoQR
import ec.edu.monster.models.RutaData
import ec.edu.monster.models.ValidacionQR
import ec.edu.monster.services.CondorException
import ec.edu.monster.services.CondorService
import ec.edu.monster.services.Frankfurter
import ec.edu.monster.services.Sesion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.math.BigDecimal

/** Mashup de mapa: ciudades y rutas de Aerolíneas Cóndor sobre Leaflet + OpenStreetMap. */
class MapaViewModel : BaseViewModel() {

    var ciudades by mutableStateOf<List<CiudadData>?>(null)
        private set
    var rutas by mutableStateOf<List<RutaData>>(emptyList())
        private set

    fun cargar() {
        if (ciudades != null) return
        ejecutar {
            rutas = CondorService.rutas()
            ciudades = CondorService.ciudades()
        }
    }
}

/** Mashup de cambio de moneda: convierte Aerolíneas Cóndor con Frankfurter y lo guarda en el registro. */
class MonedaViewModel : BaseViewModel() {

    val monedas = listOf("USD") + Frankfurter.monedas
    var monto by mutableStateOf("100")
    var origen by mutableStateOf("USD")
    var moneda by mutableStateOf(Frankfurter.monedas.first())
    var resultado by mutableStateOf<String?>(null)
        private set
    var detalle by mutableStateOf("La tasa la da Aerolíneas Cóndor (Frankfurter) y cada conversión queda en tu registro. Al pagar puedes elegir que te cobren en esa moneda.")
        private set

    /** La conversión la hace el servidor de Aerolíneas Cóndor y la guarda en el registro de actividad. */
    fun convertir() {
        val importe = monto.replace(',', '.').toBigDecimalOrNull()
        if (importe == null || importe <= BigDecimal.ZERO || importe >= BigDecimal(1_000_000_000)) {
            error = "Escribe un monto mayor que cero."
            return
        }
        if (origen == moneda) {
            error = "Elige dos monedas distintas."
            return
        }
        val de = origen
        val a = moneda
        ejecutar {
            val c = CondorService.convertirMoneda(Sesion.token, de, a, importe)
            resultado = String.format(java.util.Locale.US, "%,.2f %s", c.resultado, c.monedaDestino)
            detalle = String.format(java.util.Locale.US, "%,.2f %s = %,.2f %s. 1 %s = %s %s. Guardada en el registro como CNV-%06d.",
                c.monto, c.monedaOrigen, c.resultado, c.monedaDestino, c.monedaOrigen, c.tasa.stripTrailingZeros().toPlainString(),
                c.monedaDestino, c.idConversion)
        }
    }
}

/** Caja de Viajecitos SA: busca la orden de pago en efectivo y la cobra con el monto recibido. */
class CajaViewModel : BaseViewModel() {

    var codigo by mutableStateOf("")
    var recibido by mutableStateOf("")
    var orden by mutableStateOf<CobroEfectivoData?>(null)
        private set
    var pago by mutableStateOf<ResultadoPagoEfectivo?>(null)
        private set
    private var inicial: String? = null

    fun abrir(codigoInicial: String?) {
        if (codigoInicial.isNullOrBlank() || inicial == codigoInicial) return
        inicial = codigoInicial
        codigo = codigoInicial
        buscar()
    }

    fun buscar() {
        val texto = codigo.trim()
        if (texto.isEmpty()) {
            error = "Escribe el código de la orden (EF-XXXXXXXX)."
            return
        }
        pago = null
        ejecutar {
            val o = CondorService.cobroEfectivo(Sesion.token, texto)
            orden = o
            recibido = o.importeMoneda.toPlainString()
        }
    }

    fun cobrar() {
        val o = orden ?: return
        val monto = recibido.replace(',', '.').toBigDecimalOrNull()
        if (monto == null || monto <= BigDecimal.ZERO) {
            error = "Escribe el monto que entregó el cliente."
            return
        }
        ejecutar {
            pago = CondorService.pagarEfectivo(Sesion.token, o.codigoPago, monto)
            orden = null
        }
    }
}

/** Registro (log) de pagos hechos y cambios de moneda, con la moneda y la tasa usadas. */
class RegistroViewModel : BaseViewModel() {

    var registro by mutableStateOf<List<RegistroData>?>(null)
        private set

    fun cargar() = ejecutar { registro = CondorService.registro(Sesion.token) }
}

/** Historial de pagos QR. */
class PagosQrViewModel : BaseViewModel() {

    var contenido by mutableStateOf("")
    var pagos by mutableStateOf<List<PagoQRData>?>(null)
        private set

    fun cargar() = ejecutar { pagos = CondorService.pagosQR(Sesion.token) }
}

/** Cobro QR: muestra el código, espera el pago (consulta cada 4 s) y permite pagarlo con una billetera. */
class CobroQrViewModel : BaseViewModel() {

    var cobro by mutableStateOf<ValidacionQR?>(null)
        private set
    var billeteras by mutableStateOf<List<BilleteraData>>(emptyList())
        private set
    var billetera by mutableStateOf<BilleteraData?>(null)
    var pago by mutableStateOf<ResultadoPagoQR?>(null)
        private set
    var estado by mutableStateOf<String?>(null)
        private set
    private var reloj: Job? = null

    fun cargar(contenido: String) {
        if (cobro != null) return
        ejecutar {
            val v = CondorService.validarQR(Sesion.token, contenido)
            cobro = v
            estado = v.estado
            if (v.codigo == 1) {
                billeteras = CondorService.billeteras(Sesion.token)
                billetera = billeteras.firstOrNull()
                vigilar(v.token!!)
            }
        }
    }

    private fun vigilar(token: String) {
        reloj?.cancel()
        reloj = viewModelScope.launch {
            while (isActive && estado == "PENDIENTE") {
                delay(4000)
                try {
                    estado = CondorService.validarQR(Sesion.token, token).estado
                } catch (e: CondorException) {
                    // se reintenta en el siguiente turno
                }
            }
        }
    }

    fun pagar() {
        val b = billetera ?: return
        val token = cobro?.token ?: return
        ejecutar {
            val r = CondorService.pagarQR(Sesion.token, b.numero, token)
            if (r.codigo == 1) {
                pago = r
                estado = "PAGADO"
            } else {
                error = r.mensaje
            }
        }
    }

    /** Número de compra del concepto «Compra #N». */
    fun idCompra(): Int? = cobro?.concepto?.substringAfterLast('#')?.toIntOrNull()

    override fun onCleared() {
        reloj?.cancel()
    }
}
