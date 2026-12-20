package ec.edu.monster.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ec.edu.monster.models.CompraData
import ec.edu.monster.ui.components.Cargando
import ec.edu.monster.ui.components.Error
import ec.edu.monster.ui.components.Fila
import ec.edu.monster.ui.components.Nota
import ec.edu.monster.ui.components.Pantalla
import ec.edu.monster.ui.components.Tarjeta
import ec.edu.monster.ui.components.Titulo
import ec.edu.monster.ui.components.convertir
import ec.edu.monster.ui.components.dinero
import ec.edu.monster.ui.components.fecha
import ec.edu.monster.ui.components.fechaHora
import ec.edu.monster.ui.theme.Marino
import ec.edu.monster.ui.theme.Verde
import ec.edu.monster.ui.viewmodels.ComprasViewModel
import ec.edu.monster.ui.viewmodels.FacturaViewModel

@Composable
fun ComprasScreen(alAbrir: (CompraData) -> Unit, alVolver: () -> Unit, vm: ComprasViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.cargar() }
    Pantalla("Mis compras", alVolver) {
        Error(vm.error)
        val compras = vm.compras
        when {
            compras == null -> if (vm.ocupado) Cargando()
            compras.isEmpty() -> Nota("Todavía no tienes compras.")
            else -> compras.forEach { c ->
                Box(Modifier.clickable { alAbrir(c) }) {
                    Tarjeta {
                        Fila("Compra #${c.idCompra}", dinero(c.totalMoneda, c.moneda), Verde)
                        Text(c.vuelos, fontWeight = FontWeight.SemiBold)
                        Nota("${fechaHora(c.fecha)} · ${c.metodoPago} · ${c.estado}")
                        Nota(c.numeroFactura?.let { "Factura $it" } ?: if (c.tokenQR != null) "Pendiente de pago con QR: toca para pagar"
                            else if (c.codigoEfectivo != null) "Orden ${c.codigoEfectivo}: paga en caja (toca para abrir)" else "Sin factura")
                    }
                }
            }
        }
    }
}

@Composable
fun FacturaScreen(idCompra: Int, alVolver: () -> Unit, vm: FacturaViewModel = viewModel()) {
    LaunchedEffect(idCompra) { vm.cargar(idCompra) }
    Pantalla("Factura", alVolver) {
        Error(vm.error)
        val f = vm.factura
        if (f == null) {
            if (vm.ocupado) Cargando() else if (vm.cargada) Nota("Esta compra todavía no tiene factura.")
            return@Pantalla
        }
        Tarjeta {
            Text("Factura ${f.numero}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Marino)
            Nota("Emitida el ${fechaHora(f.fecha)} · ${f.estado} · Pago ${f.metodoPago}")
            Nota("Pasajero: ${f.pasajero} (${f.email})")
        }
        f.detalle.forEach { d ->
            Tarjeta {
                Fila("${d.numeroVuelo} ${d.ciudadOrigen}-${d.ciudadDestino}", dinero(d.subtotal))
                Nota("${fechaHora(d.horaSalida)} · asientos ${d.asientos}")
                Nota("${d.cantidad} x ${dinero(d.precioUnitario)}")
            }
        }
        Tarjeta {
            Fila("Subtotal", dinero(f.subtotal))
            Fila("IVA 15%", dinero(f.iva))
            Fila("Total", dinero(f.total) + " USD", Verde)
            if (f.moneda != "USD") {
                HorizontalDivider()
                Fila("Moneda de pago", f.moneda)
                Fila("Cobrado", dinero(f.totalMoneda, f.moneda), Verde)
                Nota("1 USD = ${f.tasaCambio.stripTrailingZeros().toPlainString()} ${f.moneda}")
            }
        }
        vm.cuotas?.let { cuotas ->
            Titulo("Tabla de amortización (${f.moneda})")
            val m = { v: java.math.BigDecimal -> dinero(convertir(v, f.tasaCambio), f.moneda) }
            Tarjeta {
                Column(Modifier.horizontalScroll(rememberScrollState())) {
                    FilaTabla(listOf("Cuota", "Capital", "Interés", "Valor", "Saldo", "Vence"), true)
                    cuotas.forEach { c -> FilaTabla(listOf("${c.numero}", m(c.capital), m(c.interes), m(c.valorCuota), m(c.saldo), fecha(c.vencimiento)), false) }
                }
                val interes = cuotas.fold(java.math.BigDecimal.ZERO) { s, c -> s + c.interes }
                Nota("Intereses ${m(interes)} · Total a pagar ${m(f.total + interes)}")
            }
        }
    }
}

@Composable
private fun FilaTabla(celdas: List<String>, encabezado: Boolean) {
    Row(Modifier.padding(vertical = 4.dp)) {
        celdas.forEachIndexed { i, t ->
            Text(t, Modifier.width(if (i == 0) 52.dp else 96.dp), fontSize = 13.sp, textAlign = if (i == 0) TextAlign.Start else TextAlign.End,
                fontWeight = if (encabezado) FontWeight.Bold else FontWeight.Normal, color = if (encabezado) Marino else androidx.compose.ui.graphics.Color.Unspecified)
        }
    }
}
