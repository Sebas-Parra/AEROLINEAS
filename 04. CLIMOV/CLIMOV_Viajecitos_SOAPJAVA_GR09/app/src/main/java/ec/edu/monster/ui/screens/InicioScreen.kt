package ec.edu.monster.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ec.edu.monster.services.Sesion
import ec.edu.monster.ui.components.Nota
import ec.edu.monster.ui.components.Pantalla
import ec.edu.monster.ui.theme.Azul
import ec.edu.monster.ui.theme.Marino
import ec.edu.monster.ui.theme.Rojo

/** Menú principal del viajero. */
@Composable
fun InicioScreen(ir: (String) -> Unit, alSalir: () -> Unit) {
    Pantalla("Viajecitos SA", alVolver = null) {
        Text("Hola, ${Sesion.datos?.nombre ?: ""}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Marino)
        Nota("¿A dónde viajas hoy?")
        Opcion(Icons.Filled.FlightTakeoff, "Buscar vuelos", "Origen, destino y fecha; compra tus asientos") { ir("vuelos") }
        Opcion(Icons.Filled.ReceiptLong, "Mis compras", "Facturas y tablas de amortización") { ir("compras") }
        Opcion(Icons.Filled.Map, "Mapa de rutas", "Leaflet + OpenStreetMap + OSRM") { ir("mapa") }
        Opcion(Icons.Filled.CurrencyExchange, "Cambio de moneda", "Tasas de Frankfurter; se guarda en el registro") { ir("moneda") }
        Opcion(Icons.Filled.QrCodeScanner, "Pagos QR", "Escanea y paga un cobro con tu billetera") { ir("pagos") }
        Opcion(Icons.Filled.Payments, "Caja (efectivo)", "Cobra una orden de pago en efectivo") { ir("caja") }
        Opcion(Icons.Filled.History, "Registro", "Pagos hechos y cambios de moneda") { ir("registro") }
        Opcion(Icons.AutoMirrored.Filled.Logout, "Cerrar sesión", "", Rojo, alSalir)
    }
}

@Composable
private fun Opcion(icono: ImageVector, titulo: String, detalle: String, color: Color = Azul, alTocar: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = alTocar), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = if (color == Rojo) Rojo else Marino)
                if (detalle.isNotEmpty()) Nota(detalle)
            }
        }
    }
}
