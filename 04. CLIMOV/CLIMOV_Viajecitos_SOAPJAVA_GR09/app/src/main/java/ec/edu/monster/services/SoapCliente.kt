package ec.edu.monster.services

import org.ksoap2.SoapEnvelope
import org.ksoap2.SoapFault
import org.ksoap2.serialization.SoapObject
import org.ksoap2.serialization.SoapSerializationEnvelope
import org.kxml2.io.KXmlParser
import org.kxml2.io.KXmlSerializer
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Error que la app muestra tal cual. sesionVencida obliga a volver al inicio de sesión. */
class CondorException(mensaje: String, val sesionVencida: Boolean = false) : Exception(mensaje)

/**
 * Llamadas SOAP 1.1 (document/literal) a los servicios JAX-WS de Aerolíneas Cóndor.
 * kSOAP2 arma y lee el sobre; el envío se hace con HttpURLConnection para leer también el cuerpo
 * de las respuestas HTTP 500, donde viaja el SOAP Fault con el mensaje para el usuario.
 */
object SoapCliente {

    const val NAMESPACE = "http://ws.monster.edu.ec/"

    /** Parámetro de una operación. Un valor List agrega un elemento por cada objeto (por ejemplo, detalle de la compra). */
    class Parametro(val nombre: String, val valor: Any?)

    /** Devuelve el elemento de respuesta (por ejemplo loginResponse) con sus hijos. */
    fun llamar(servidor: String, servicio: String, operacion: String, vararg parametros: Parametro): SoapObject {
        val pedido = SoapObject(NAMESPACE, operacion)
        for (p in parametros) {
            when (val v = p.valor) {
                null -> Unit
                is List<*> -> v.forEach { pedido.addProperty(p.nombre, it) }
                else -> pedido.addProperty(p.nombre, v.toString())
            }
        }
        val sobre = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            implicitTypes = true
            setAddAdornments(false)
            setOutputSoapObject(pedido)
        }
        val salida = ByteArrayOutputStream()
        KXmlSerializer().apply {
            setOutput(salida, "UTF-8")
            sobre.write(this)
            flush()
        }

        val conexion = try {
            (URL("${servidor.trimEnd('/')}/$servicio").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "text/xml; charset=utf-8")
                setRequestProperty("SOAPAction", "\"\"")
                setRequestProperty("ngrok-skip-browser-warning", "true")
                outputStream.use { it.write(salida.toByteArray()) }
            }
        } catch (e: IOException) {
            throw CondorException("No se pudo conectar con Aerolíneas Cóndor en $servidor. Revisa la dirección del servidor y que Payara esté iniciado.")
        }
        try {
            val codigo = conexion.responseCode
            val cuerpo = (if (codigo >= 400) conexion.errorStream else conexion.inputStream)
                ?: throw CondorException("Aerolíneas Cóndor respondió HTTP $codigo sin contenido.")
            cuerpo.use {
                val lector = KXmlParser()
                lector.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
                lector.setInput(it, "UTF-8")
                sobre.parse(lector)
            }
        } catch (e: IOException) {
            throw CondorException("Se perdió la conexión con Aerolíneas Cóndor. Inténtalo de nuevo.")
        } catch (e: org.xmlpull.v1.XmlPullParserException) {
            throw CondorException("La respuesta de Aerolíneas Cóndor no es un mensaje SOAP válido.")
        } finally {
            conexion.disconnect()
        }
        return when (val cuerpo = sobre.bodyIn) {
            is SoapFault -> {
                val mensaje = cuerpo.faultstring ?: "Error del servidor de Aerolíneas Cóndor."
                throw CondorException(mensaje, mensaje.startsWith("Sesión no válida"))
            }
            is SoapObject -> cuerpo
            else -> throw CondorException("Respuesta inesperada de Aerolíneas Cóndor.")
        }
    }

    /** Objeto anidado para un parámetro complejo (sus hijos van sin espacio de nombres, como pide JAX-WS). */
    fun objeto(nombre: String, vararg campos: Pair<String, Any>): SoapObject =
        SoapObject("", nombre).apply { campos.forEach { (k, v) -> addProperty(k, v.toString()) } }
}

// ------------------------------------------------------------------ lectura de SoapObject

/** Hijos con ese nombre (los elementos de una lista). */
fun SoapObject.hijos(nombre: String): List<SoapObject> =
    (0 until propertyCount).mapNotNull { i ->
        val info = org.ksoap2.serialization.PropertyInfo()
        getPropertyInfo(i, info)
        if (info.name == nombre) getProperty(i) as? SoapObject else null
    }

fun SoapObject.hijo(nombre: String): SoapObject? = hijos(nombre).firstOrNull()

fun SoapObject.texto(nombre: String): String? =
    if (hasProperty(nombre)) getPropertySafelyAsString(nombre)?.takeIf { it.isNotEmpty() && it != "anyType{}" } else null

fun SoapObject.cadena(nombre: String): String = texto(nombre) ?: ""

fun SoapObject.entero(nombre: String): Int = texto(nombre)?.toIntOrNull() ?: 0

fun SoapObject.decimal(nombre: String): java.math.BigDecimal = texto(nombre)?.toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO

fun SoapObject.decimalONulo(nombre: String): java.math.BigDecimal? = texto(nombre)?.toBigDecimalOrNull()
