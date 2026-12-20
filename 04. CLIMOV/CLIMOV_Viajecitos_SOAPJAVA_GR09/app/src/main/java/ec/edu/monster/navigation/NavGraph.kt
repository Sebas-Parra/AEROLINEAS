package ec.edu.monster.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ec.edu.monster.models.VueloData
import ec.edu.monster.services.CondorService
import ec.edu.monster.services.Sesion
import ec.edu.monster.ui.screens.CajaScreen
import ec.edu.monster.ui.screens.CobroQrScreen
import ec.edu.monster.ui.screens.CompraScreen
import ec.edu.monster.ui.screens.ComprasScreen
import ec.edu.monster.ui.screens.FacturaScreen
import ec.edu.monster.ui.screens.InicioScreen
import ec.edu.monster.ui.screens.LoginScreen
import ec.edu.monster.ui.screens.MapaScreen
import ec.edu.monster.ui.screens.MonedaScreen
import ec.edu.monster.ui.screens.PagosQrScreen
import ec.edu.monster.ui.screens.RegistroScreen
import ec.edu.monster.ui.screens.VuelosScreen
import ec.edu.monster.ui.viewmodels.Eventos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Vuelo elegido en la búsqueda, para la pantalla de compra. */
private object Seleccion {
    var vuelo: VueloData? = null
}

@Composable
fun NavGraph(nav: NavHostController = rememberNavController()) {
    val vencida by Eventos.sesionVencida.collectAsState()
    LaunchedEffect(vencida) {
        if (vencida) {
            Sesion.cerrar()
            nav.navigate(Screen.Login.ruta) { popUpTo(0) }
            Eventos.sesionVencida.value = false
        }
    }
    val volver: () -> Unit = { nav.popBackStack() }
    NavHost(nav, startDestination = Screen.Login.ruta) {
        composable(Screen.Login.ruta) {
            LoginScreen(alEntrar = { nav.navigate(Screen.Inicio.ruta) { popUpTo(Screen.Login.ruta) { inclusive = true } } })
        }
        composable(Screen.Inicio.ruta) {
            InicioScreen(ir = { nav.navigate(it) }, alSalir = {
                val token = Sesion.token
                CoroutineScope(Dispatchers.IO).launch { runCatching { CondorService.logout(token) } }
                Sesion.cerrar()
                nav.navigate(Screen.Login.ruta) { popUpTo(0) }
            })
        }
        composable(
            Screen.Vuelos.ruta,
            arguments = listOf(navArgument("origen") { type = NavType.StringType; nullable = true }, navArgument("destino") { type = NavType.StringType; nullable = true })
        ) { e ->
            VuelosScreen(e.arguments?.getString("origen"), e.arguments?.getString("destino"), alComprar = {
                Seleccion.vuelo = it
                nav.navigate(Screen.Compra.ruta)
            }, alVolver = volver)
        }
        composable(Screen.Compra.ruta) {
            val vuelo = Seleccion.vuelo
            if (vuelo == null) volver() else CompraScreen(vuelo, alTerminar = { r ->
                val destino = when {
                    r.tokenQR != null -> Screen.CobroQr.de(r.tokenQR)
                    r.codigoEfectivo != null -> Screen.Caja.de(r.codigoEfectivo)
                    else -> Screen.Factura.de(r.idCompra!!)
                }
                nav.navigate(destino) { popUpTo(Screen.Compra.ruta) { inclusive = true } }
            }, alVolver = volver)
        }
        composable(Screen.Compras.ruta) {
            ComprasScreen(alAbrir = { c ->
                when {
                    c.numeroFactura != null -> nav.navigate(Screen.Factura.de(c.idCompra))
                    c.tokenQR != null -> nav.navigate(Screen.CobroQr.de(c.tokenQR))
                    c.codigoEfectivo != null -> nav.navigate(Screen.Caja.de(c.codigoEfectivo))
                }
            }, alVolver = volver)
        }
        composable(Screen.Factura.ruta, arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
            FacturaScreen(e.arguments!!.getInt("id"), alVolver = volver)
        }
        composable(Screen.Mapa.ruta) {
            MapaScreen(alBuscar = { o, d -> nav.navigate(Screen.Vuelos.de(o, d)) }, alVolver = volver)
        }
        composable(Screen.Moneda.ruta) { MonedaScreen(alVolver = volver) }
        composable(Screen.Caja.ruta, arguments = listOf(navArgument("codigo") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
            CajaScreen(e.arguments?.getString("codigo"), alFactura = { nav.navigate(Screen.Factura.de(it)) }, alVolver = volver)
        }
        composable(Screen.Registro.ruta) { RegistroScreen(alConvertir = { nav.navigate(Screen.Moneda.ruta) }, alVolver = volver) }
        composable(Screen.PagosQr.ruta) {
            PagosQrScreen(alAbrir = { nav.navigate(Screen.CobroQr.de(it)) }, alVolver = volver)
        }
        composable(Screen.CobroQr.ruta, arguments = listOf(navArgument("contenido") { type = NavType.StringType })) { e ->
            CobroQrScreen(e.arguments!!.getString("contenido")!!, alPagado = { id ->
                // La factura solo la ve quien hizo la compra; si el pago era de otra persona se vuelve atrás.
                if (id != null) nav.navigate(Screen.Factura.de(id)) { popUpTo(Screen.CobroQr.ruta) { inclusive = true } } else volver()
            }, alVolver = volver)
        }
    }
}

sealed class Screen(val ruta: String) {
    data object Login : Screen("login")
    data object Inicio : Screen("inicio")
    data object Vuelos : Screen("vuelos?origen={origen}&destino={destino}") {
        fun de(origen: String, destino: String) = "vuelos?origen=$origen&destino=$destino"
    }
    data object Compra : Screen("compra")
    data object Compras : Screen("compras")
    data object Factura : Screen("factura/{id}") {
        fun de(id: Int) = "factura/$id"
    }
    data object Mapa : Screen("mapa")
    data object Moneda : Screen("moneda")
    data object PagosQr : Screen("pagos")
    data object Registro : Screen("registro")
    data object Caja : Screen("caja?codigo={codigo}") {
        fun de(codigo: String) = "caja?codigo=$codigo"
    }
    data object CobroQr : Screen("cobro/{contenido}") {
        fun de(contenido: String) = "cobro/" + Uri.encode(contenido)
    }
}
