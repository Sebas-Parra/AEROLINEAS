package ec.edu.monster.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ec.edu.monster.ui.theme.Borde
import ec.edu.monster.ui.theme.Fondo
import ec.edu.monster.ui.theme.Gris
import ec.edu.monster.ui.theme.Marino
import ec.edu.monster.ui.theme.Rojo
import ec.edu.monster.ui.theme.Tinta
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// ------------------------------------------------------------------ formato

fun dinero(valor: BigDecimal?, moneda: String = "USD"): String =
    if (valor == null) "-" else if (moneda == "USD") String.format(Locale.US, "$%,.2f", valor) else String.format(Locale.US, "%s %,.2f", moneda, valor)

fun convertir(dolares: BigDecimal, tasa: BigDecimal): BigDecimal = dolares.multiply(tasa).setScale(2, RoundingMode.HALF_UP)

fun fechaHora(iso: String?): String = if (iso.isNullOrEmpty()) "" else LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))

fun hora(iso: String?): String = if (iso.isNullOrEmpty()) "" else LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("HH:mm"))

fun fecha(iso: String?): String = if (iso.isNullOrEmpty()) "" else LocalDate.parse(iso.take(10)).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

// ------------------------------------------------------------------ controles

/** Pantalla con barra superior azul marino y botón para volver. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pantalla(titulo: String, alVolver: (() -> Unit)?, abajo: @Composable () -> Unit = {}, desplazable: Boolean = true, contenido: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        containerColor = Fondo,
        topBar = {
            TopAppBar(
                title = { Text(titulo, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (alVolver != null) IconButton(onClick = alVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Marino, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        },
        bottomBar = abajo
    ) { relleno ->
        val base = Modifier.padding(relleno).fillMaxSize()
        Column(
            (if (desplazable) base.verticalScroll(rememberScrollState()) else base).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = contenido
        )
    }
}

@Composable
fun Tarjeta(contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Borde),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = contenido)
    }
}

@Composable
fun Titulo(texto: String) = Text(texto, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Marino)

@Composable
fun Nota(texto: String, color: Color = Gris) = Text(texto, fontSize = 14.sp, color = color)

@Composable
fun Error(texto: String?) {
    if (!texto.isNullOrEmpty()) Text(texto, color = Rojo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Fila(etiqueta: String, valor: String, color: Color = Tinta) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, color = Gris)
        Text(valor, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Boton(texto: String, onClick: () -> Unit, habilitado: Boolean = true, ocupado: Boolean = false, primario: Boolean = true) {
    val m = Modifier.fillMaxWidth()
    if (primario) {
        Button(onClick = onClick, enabled = habilitado && !ocupado, modifier = m, shape = RoundedCornerShape(10.dp)) { ContenidoBoton(texto, ocupado) }
    } else {
        OutlinedButton(onClick = onClick, enabled = habilitado && !ocupado, modifier = m, shape = RoundedCornerShape(10.dp)) { ContenidoBoton(texto, ocupado) }
    }
}

@Composable
private fun ContenidoBoton(texto: String, ocupado: Boolean) {
    if (ocupado) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(texto, modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
fun Campo(etiqueta: String, valor: String, alCambiar: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), oculto: Boolean = false,
          teclado: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default) {
    OutlinedTextField(
        value = valor, onValueChange = alCambiar, label = { Text(etiqueta) }, singleLine = true, modifier = modifier, keyboardOptions = teclado,
        visualTransformation = if (oculto) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None
    )
}

/** Lista desplegable de solo lectura. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Selector(etiqueta: String, opciones: List<T>, elegida: T, texto: (T) -> String, alElegir: (T) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = modifier) {
        OutlinedTextField(
            value = texto(elegida), onValueChange = {}, readOnly = true, label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) }, modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { o -> DropdownMenuItem(text = { Text(texto(o)) }, onClick = { alElegir(o); abierto = false }) }
        }
    }
}

@Composable
fun Cargando() {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
