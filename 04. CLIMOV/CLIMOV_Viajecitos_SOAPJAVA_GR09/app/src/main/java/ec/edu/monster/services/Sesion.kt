package ec.edu.monster.services

import android.content.Context
import ec.edu.monster.BuildConfig
import ec.edu.monster.models.SesionData

/** Sesión del viajero y dirección del servidor SOAP (se guarda para el próximo inicio). */
object Sesion {

    var servidor: String = BuildConfig.SOAP_URL
        private set
    var datos: SesionData? = null
    val token: String get() = datos?.sesion ?: ""

    /** Moneda de pago elegida: se conserva entre la compra y el cobro QR. */
    var moneda: String = "USD"

    fun cargar(context: Context) {
        servidor = context.getSharedPreferences("viajecitos", Context.MODE_PRIVATE).getString("servidor", BuildConfig.SOAP_URL) ?: BuildConfig.SOAP_URL
    }

    fun cambiarServidor(context: Context, url: String) {
        servidor = url.trim().trimEnd('/')
        context.getSharedPreferences("viajecitos", Context.MODE_PRIVATE).edit().putString("servidor", servidor).apply()
    }

    fun cerrar() {
        datos = null
    }
}
