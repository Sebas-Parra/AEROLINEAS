package ec.edu.monster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ec.edu.monster.models.AsientoData
import ec.edu.monster.models.CuotaData
import ec.edu.monster.models.ResultadoCompra
import ec.edu.monster.models.VueloData
import ec.edu.monster.ui.components.Boton
import ec.edu.monster.ui.components.Campo
import ec.edu.monster.ui.components.Cargando
import ec.edu.monster.ui.components.Error
import ec.edu.monster.ui.components.Fila
import ec.edu.monster.ui.components.Nota
import ec.edu.monster.ui.components.Pantalla
import ec.edu.monster.ui.components.Selector
import ec.edu.monster.ui.components.Tarjeta
import ec.edu.monster.ui.components.Titulo
import ec.edu.monster.ui.components.convertir
import ec.edu.monster.ui.components.dinero
import ec.edu.monster.ui.components.fechaHora
import ec.edu.monster.ui.theme.Azul
import ec.edu.monster.ui.theme.Libre
import ec.edu.monster.ui.theme.Ocupado
import ec.edu.monster.ui.theme.Pendiente
import ec.edu.monster.ui.theme.Tinta
import ec.edu.monster.ui.theme.Verde
import ec.edu.monster.ui.viewmodels.CompraViewModel
import java.math.BigDecimal

private val NOMBRE_METODO = mapOf("CONTADO" to "Contado", "CREDITO" to "Crédito", "QR" to "Código QR", "EFECTIVO" to "Efectivo en caja")

@Composable
fun CompraScreen(vuelo: VueloData, alTerminar: (ResultadoCompra) -> Unit, alVolver: () -> Unit, vm: CompraViewModel = viewModel()) {
    LaunchedEffect(vuelo.idVuelo) { vm.iniciar(vuelo) }
    val tasa = vm.tasa
    val total = vm.total()
    val listo = vm.elegidos.isNotEmpty() && tasa != null
    Pantalla("Comprar ${vuelo.numeroVuelo}", alVolver, abajo = {
        Surface(shadowElevation = 6.dp) {
            Box(Modifier.padding(16.dp)) {
                Boton(if (listo) "Confirmar compra: ${dinero(convertir(total, tasa!!.tasa), tasa.moneda)}" else "Confirmar compra",
                    { vm.comprar(alTerminar) }, habilitado = listo, ocupado = vm.ocupado)
            }
        }
    }) {
        Tarjeta {
            Titulo("${vuelo.ciudadOrigen} a ${vuelo.ciudadDestino}, ${fechaHora(vuelo.horaSalida)}")
            Fila("Valor por asiento", dinero(vuelo.valor))
            Campo("Nombre del pasajero", vm.pasajero, { vm.pasajero = it; vm.cambio() })
            Campo("Email del pasajero", vm.email, { vm.email = it; vm.cambio() }, teclado = KeyboardOptions(keyboardType = KeyboardType.Email))
        }
        Tarjeta {
            Titulo("Selecciona tus asientos")
            Leyenda()
            if (vm.asientos.isEmpty() && vm.ocupado) Cargando() else Cabina(vm.asientos, vm.elegidos, vm::alternar)
        }
        Tarjeta {
            Selector("Método de pago", CompraViewModel.METODOS, vm.metodo, { NOMBRE_METODO.getValue(it) }, { vm.metodo = it; vm.cambio() })
            if (vm.metodo == "CREDITO") {
                Selector("Cuotas (12% anual)", (2..24).toList(), vm.cuotas, { "$it cuotas" }, { vm.cuotas = it; vm.cambio() })
            }
            Selector("Moneda de pago", CompraViewModel.MONEDAS, vm.moneda, { it }, vm::elegirMoneda)
            if (vm.elegidos.isEmpty()) {
                Nota("Aún no eliges asientos")
            } else if (tasa == null) {
                Nota("Consultando la tasa de cambio…")
            } else {
                Text("${vm.elegidos.sortedWith(compareBy({ it.length }, { it })).joinToString(", ")}: ${dinero(convertir(total, tasa.tasa), tasa.moneda)} con IVA",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Verde)
                if (tasa.moneda != "USD") {
                    Nota("${dinero(total)} USD. 1 USD = ${tasa.tasa.stripTrailingZeros().toPlainString()} ${tasa.moneda}, tasa del ${tasa.fecha}. Se te cobra en ${tasa.moneda}.")
                }
            }
            Error(vm.error)
        }
    }
    vm.plan?.let { plan -> PlanCredito(plan, tasa?.moneda ?: "USD", tasa?.tasa ?: BigDecimal.ONE, { vm.comprar(alTerminar) }, { vm.plan = null }) }
}

@Composable
private fun Leyenda() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("Libre" to Libre, "Tuyo" to Azul, "Pendiente" to Pendiente, "Ocupado" to Ocupado).forEach { (texto, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(color))
                Spacer(Modifier.width(4.dp))
                Text(texto, fontSize = 13.sp)
            }
        }
    }
}

/** Cabina de 6 asientos por fila (A-C, pasillo, D-F). */
@Composable
private fun Cabina(asientos: List<AsientoData>, elegidos: List<String>, alTocar: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        asientos.chunked(6).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                fila.forEachIndexed { i, a ->
                    if (i == 3) Spacer(Modifier.width(14.dp))
                    val elegido = a.asiento in elegidos
                    val fondo = when {
                        elegido -> Azul
                        a.estado == "DISPONIBLE" -> Libre
                        a.estado == "PENDIENTE" -> Pendiente
                        else -> Ocupado
                    }
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)).background(fondo)
                            .clickable(enabled = a.estado == "DISPONIBLE") { alTocar(a.asiento) },
                        contentAlignment = Alignment.Center
                    ) { Text(a.asiento, fontSize = 12.sp, color = if (elegido) Color.White else Tinta) }
                }
            }
        }
    }
}

@Composable
private fun PlanCredito(plan: List<CuotaData>, moneda: String, tasa: BigDecimal, alConfirmar: () -> Unit, alCancelar: () -> Unit) {
    val intereses = plan.fold(BigDecimal.ZERO) { s, c -> s + c.interes }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Compra a crédito") },
        text = { Text("${plan.size} cuotas de ${dinero(convertir(plan.first().valorCuota, tasa), moneda)}.\nIntereses: ${dinero(convertir(intereses, tasa), moneda)}") },
        confirmButton = { TextButton(onClick = alConfirmar) { Text("Confirmar") } },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
}
