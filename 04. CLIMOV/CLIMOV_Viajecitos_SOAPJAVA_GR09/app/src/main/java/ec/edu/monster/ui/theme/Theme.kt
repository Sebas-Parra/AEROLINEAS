package ec.edu.monster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Marino = Color(0xFF1E3C72)
val Azul = Color(0xFF1A6FC4)
val Fondo = Color(0xFFF6F8FB)
val Tinta = Color(0xFF1F2A3D)
val Gris = Color(0xFF5D6B82)
val Verde = Color(0xFF157347)
val Rojo = Color(0xFF8C1D18)
val Borde = Color(0xFFDFE5EE)
val Libre = Color(0xFFE3F5E9)
val Pendiente = Color(0xFFFFE9C7)
val Ocupado = Color(0xFFFADCDC)

private val Colores = lightColorScheme(
    primary = Azul, onPrimary = Color.White, secondary = Marino, background = Fondo, surface = Color.White,
    onBackground = Tinta, onSurface = Tinta, error = Rojo
)

@Composable
fun ViajecitosTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, content = content)
}
