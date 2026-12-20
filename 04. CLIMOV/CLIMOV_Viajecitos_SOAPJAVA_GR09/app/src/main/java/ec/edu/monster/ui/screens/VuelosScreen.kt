package ec.edu.monster.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ec.edu.monster.models.VueloData
import ec.edu.monster.ui.components.Boton
import ec.edu.monster.ui.components.Campo
import ec.edu.monster.ui.components.Error
import ec.edu.monster.ui.components.Fila
import ec.edu.monster.ui.components.Nota
import ec.edu.monster.ui.components.Pantalla
import ec.edu.monster.ui.components.Tarjeta
import ec.edu.monster.ui.components.Titulo
import ec.edu.monster.ui.components.dinero
import ec.edu.monster.ui.components.fechaHora
import ec.edu.monster.ui.components.hora
import ec.edu.monster.ui.theme.Marino
import ec.edu.monster.ui.theme.Rojo
import ec.edu.monster.ui.theme.Verde
import ec.edu.monster.ui.viewmodels.VuelosViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VuelosScreen(origen: String?, destino: String?, alComprar: (VueloData) -> Unit, alVolver: () -> Unit, vm: VuelosViewModel = viewModel()) {
    var calendario by remember { mutableStateOf(false) }
    LaunchedEffect(origen, destino) {
        // desde el mapa de rutas llega la ruta elegida
        if (origen != null && destino != null) {
            vm.origen = origen
            vm.destino = destino
            vm.buscar()
        }
    }
    val mayusculas = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
    Pantalla("Buscar vuelos", alVolver) {
        Tarjeta {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Campo("Origen", vm.origen, { vm.origen = it.take(3).uppercase() }, Modifier.weight(1f), teclado = mayusculas)
                Campo("Destino", vm.destino, { vm.destino = it.take(3).uppercase() }, Modifier.weight(1f), teclado = mayusculas)
            }
            OutlinedButton(onClick = { calendario = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Fecha de viaje: " + vm.fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
            }
            Error(vm.error)
            Boton("Buscar vuelos", vm::buscar, ocupado = vm.ocupado)
        }
        if (vm.buscado) {
            val m = vm.mayor
            if (m == null) {
                Tarjeta {
                    Text("Vuelo no Disponible", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Rojo)
                    Nota("Prueba con otra fecha o revisa los destinos en el mapa de rutas.")
                }
            } else {
                Tarjeta {
                    Nota("Vuelo de mayor valor")
                    Text("${m.numeroVuelo}: ${m.ciudadOrigen} a ${m.ciudadDestino}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Marino)
                    Fila(fechaHora(m.horaSalida), dinero(m.valor), Verde)
                }
                Titulo("Vuelos disponibles (${vm.vuelos.size})")
                vm.vuelos.forEach { v ->
                    androidx.compose.foundation.layout.Box(Modifier.clickable(enabled = v.disponibles > 0) { alComprar(v) }) {
                        Tarjeta {
                            Fila("${v.numeroVuelo}  ${v.ciudadOrigen}-${v.ciudadDestino}", dinero(v.valor), Verde)
                            Fila("Sale a las ${hora(v.horaSalida)}", "${v.disponibles} / ${v.capacidad} asientos")
                            Nota(if (v.disponibles > 0) "Toca para comprar" else "Vuelo lleno")
                        }
                    }
                }
            }
        }
    }
    if (calendario) {
        val hoy = LocalDate.now()
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = vm.fecha.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isBefore(hoy)
            }
        )
        DatePickerDialog(
            onDismissRequest = { calendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { vm.fecha = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    calendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { calendario = false }) { Text("Cancelar") } }
        ) { DatePicker(state = estado) }
    }
}

