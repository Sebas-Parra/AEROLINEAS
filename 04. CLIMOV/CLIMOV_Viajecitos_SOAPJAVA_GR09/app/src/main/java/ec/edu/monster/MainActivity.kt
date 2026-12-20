package ec.edu.monster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ec.edu.monster.navigation.NavGraph
import ec.edu.monster.services.Sesion
import ec.edu.monster.ui.theme.ViajecitosTheme

/** Viajecitos SA: cliente SOAP móvil (Kotlin + Jetpack Compose + kSOAP2) de Aerolíneas Cóndor. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sesion.cargar(this)
        setContent { ViajecitosTheme { NavGraph() } }
    }
}
