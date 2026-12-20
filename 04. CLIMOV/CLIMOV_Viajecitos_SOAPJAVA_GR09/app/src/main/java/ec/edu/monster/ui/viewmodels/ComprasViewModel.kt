package ec.edu.monster.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ec.edu.monster.models.CompraData
import ec.edu.monster.models.CuotaData
import ec.edu.monster.models.FacturaData
import ec.edu.monster.services.CondorService
import ec.edu.monster.services.Sesion

class ComprasViewModel : BaseViewModel() {

    var compras by mutableStateOf<List<CompraData>?>(null)
        private set

    fun cargar() = ejecutar { compras = CondorService.compras(Sesion.token) }
}

/** Factura de la compra y, si fue a crédito, su tabla de amortización. */
class FacturaViewModel : BaseViewModel() {

    var factura by mutableStateOf<FacturaData?>(null)
        private set
    var cuotas by mutableStateOf<List<CuotaData>?>(null)
        private set
    var cargada by mutableStateOf(false)
        private set

    fun cargar(idCompra: Int) {
        if (cargada) return
        ejecutar {
            factura = CondorService.factura(Sesion.token, idCompra)
            if (factura?.metodoPago == "CREDITO") cuotas = CondorService.amortizacion(Sesion.token, idCompra)
            cargada = true
        }
    }
}
