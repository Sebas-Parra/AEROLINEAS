package ec.edu.monster.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL

/** Mashup de cambio de moneda: consulta directa a la API pública Frankfurter (tasas del BCE). */
object Frankfurter {

    val monedas = listOf("EUR", "PEN", "COP", "MXN", "BRL", "GBP", "CAD", "CHF", "JPY")

    data class Tasa(val tasa: BigDecimal, val fecha: String)

    suspend fun tasa(destino: String): Tasa = withContext(Dispatchers.IO) {
        val conexion = URL("https://api.frankfurter.dev/v2/rates?base=USD&quotes=$destino").openConnection() as HttpURLConnection
        try {
            conexion.connectTimeout = 15000
            conexion.readTimeout = 15000
            conexion.setRequestProperty("Accept", "application/json")
            if (conexion.responseCode != 200) throw CondorException("Frankfurter respondió HTTP ${conexion.responseCode}.")
            val filas = JSONArray(conexion.inputStream.bufferedReader().use { it.readText() })
            val fila = (0 until filas.length()).map { filas.getJSONObject(it) }.firstOrNull { it.optString("quote") == destino }
                ?: throw CondorException("Frankfurter no tiene la tasa de $destino.")
            Tasa(BigDecimal(fila.get("rate").toString()), fila.optString("date"))
        } catch (e: java.io.IOException) {
            throw CondorException("No se pudo consultar la tasa en Frankfurter. Revisa tu conexión a internet.")
        } finally {
            conexion.disconnect()
        }
    }
}
