package ec.edu.monster.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ec.edu.monster.models.AsientoData
import ec.edu.monster.models.CuotaData
import ec.edu.monster.models.ResultadoCompra
import ec.edu.monster.models.TasaCambioData
import ec.edu.monster.models.VueloData
import ec.edu.monster.services.CondorService
import ec.edu.monster.services.Sesion
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

/** Funcionalidad 3: pasajero, asientos, método de pago y moneda de cobro; registra la compra en Aerolíneas Cóndor. */
class CompraViewModel : BaseViewModel() {

    companion object {
        val MONEDAS = listOf("USD", "EUR", "PEN", "COP", "MXN", "BRL", "GBP", "CAD", "CHF", "JPY")
        val METODOS = listOf("CONTADO", "CREDITO", "QR", "EFECTIVO")
        private val IVA = BigDecimal("0.15")
    }

    lateinit var vuelo: VueloData
        private set
    var pasajero by mutableStateOf(Sesion.datos?.nombre ?: "")
    var email by mutableStateOf(Sesion.datos?.email ?: "")
    var asientos by mutableStateOf<List<AsientoData>>(emptyList())
        private set
    val elegidos = mutableStateListOf<String>()
    var metodo by mutableStateOf("CONTADO")
    var cuotas by mutableStateOf(6)
    var moneda by mutableStateOf(Sesion.moneda)
        private set
    var tasa by mutableStateOf<TasaCambioData?>(null)
        private set
    var plan by mutableStateOf<List<CuotaData>?>(null)
    private var clave = UUID.randomUUID().toString()

    fun iniciar(v: VueloData) {
        if (::vuelo.isInitialized && vuelo.idVuelo == v.idVuelo) return
        vuelo = v
        cargarAsientos()
        elegirMoneda(moneda)
    }

    fun cargarAsientos() = ejecutar {
        asientos = CondorService.asientos(vuelo.idVuelo)
        elegidos.clear()
        cambio()
    }

    fun alternar(asiento: String) {
        if (!elegidos.remove(asiento)) {
            if (elegidos.size == 9) {
                error = "Puedes comprar hasta 9 asientos por vuelo."
                return
            }
            elegidos.add(asiento)
        }
        cambio()
    }

    /** La tasa la da Aerolíneas Cóndor; es la misma con la que se registra la compra. */
    fun elegirMoneda(codigo: String) {
        moneda = codigo
        Sesion.moneda = codigo
        tasa = null
        cambio()
        ejecutar {
            val t = CondorService.tasaCambio(codigo)
            if (moneda == codigo) tasa = t
        }
    }

    fun cambio() {
        clave = UUID.randomUUID().toString() // cambió la compra
    }

    fun total(): BigDecimal {
        // La pantalla se dibuja antes de que LaunchedEffect llame a iniciar(): sin vuelo todavía, el total es 0.
        if (!::vuelo.isInitialized) return BigDecimal.ZERO
        val subtotal = vuelo.valor.multiply(BigDecimal(elegidos.size))
        return subtotal.add(subtotal.multiply(IVA).setScale(2, RoundingMode.HALF_UP))
    }

    /** A crédito primero muestra el plan de cuotas; con plan confirmado (o sin crédito) registra la compra. */
    fun comprar(alTerminar: (ResultadoCompra) -> Unit) {
        val t = tasa ?: return
        if (elegidos.isEmpty()) {
            error = "Selecciona al menos un asiento."
            return
        }
        if (metodo == "CREDITO" && plan == null) {
            ejecutar { plan = CondorService.simularCredito(total(), cuotas) }
            return
        }
        plan = null
        val orden = elegidos.sortedWith(compareBy({ it.length }, { it }))
        ejecutar {
            val r = CondorService.registrarCompra(Sesion.token, pasajero, email, vuelo.idVuelo, orden.joinToString(","), metodo,
                if (metodo == "CREDITO") cuotas else 0, clave, t.moneda)
            if (r.codigo != 1) {
                error = r.mensaje
                if (r.mensaje.contains("asiento")) asientos = CondorService.asientos(vuelo.idVuelo).also { elegidos.clear() }
            } else {
                alTerminar(r)
            }
        }
    }
}
