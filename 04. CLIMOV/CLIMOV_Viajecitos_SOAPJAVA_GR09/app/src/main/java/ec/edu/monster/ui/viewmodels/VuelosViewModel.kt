package ec.edu.monster.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ec.edu.monster.models.VueloData
import ec.edu.monster.services.CondorService
import java.time.LocalDate

/** Funcionalidad 1 y 2: ciudad origen, ciudad destino y fecha; vuelo de mayor valor o «Vuelo no Disponible». */
class VuelosViewModel : BaseViewModel() {

    var origen by mutableStateOf("UIO")
    var destino by mutableStateOf("GYE")
    var fecha by mutableStateOf(LocalDate.now().plusDays(1))
    var mayor by mutableStateOf<VueloData?>(null)
        private set
    var vuelos by mutableStateOf<List<VueloData>>(emptyList())
        private set
    var buscado by mutableStateOf(false)
        private set

    fun buscar() {
        val o = origen.trim().uppercase()
        val d = destino.trim().uppercase()
        if (!Regex("[A-Z]{3}").matches(o) || !Regex("[A-Z]{3}").matches(d)) {
            error = "Escribe códigos de 3 letras, por ejemplo UIO y GYE."
            return
        }
        ejecutar {
            val m = CondorService.vueloMayorValor(o, d, fecha)
            vuelos = if (m == null) emptyList() else CondorService.buscarVuelos(o, d, fecha)
            mayor = m
            buscado = true
        }
    }
}
