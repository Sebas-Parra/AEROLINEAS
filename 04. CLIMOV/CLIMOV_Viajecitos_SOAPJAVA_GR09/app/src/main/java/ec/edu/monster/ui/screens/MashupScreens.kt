package ec.edu.monster.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.LocationManager
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import ec.edu.monster.models.CiudadData
import ec.edu.monster.models.RutaData
import ec.edu.monster.ui.components.Boton
import ec.edu.monster.ui.components.Campo
import ec.edu.monster.ui.components.Cargando
import ec.edu.monster.ui.components.Error
import ec.edu.monster.ui.components.Fila
import ec.edu.monster.ui.components.Nota
import ec.edu.monster.ui.components.Pantalla
import ec.edu.monster.ui.components.Selector
import ec.edu.monster.ui.components.Tarjeta
import ec.edu.monster.ui.components.Titulo
import ec.edu.monster.ui.components.dinero
import ec.edu.monster.ui.components.fechaHora
import ec.edu.monster.ui.components.hora
import ec.edu.monster.ui.theme.Gris
import ec.edu.monster.ui.theme.Rojo
import ec.edu.monster.ui.theme.Verde
import ec.edu.monster.ui.viewmodels.CajaViewModel
import ec.edu.monster.ui.viewmodels.CobroQrViewModel
import ec.edu.monster.ui.viewmodels.MapaViewModel
import ec.edu.monster.ui.viewmodels.MonedaViewModel
import ec.edu.monster.ui.viewmodels.PagosQrViewModel
import ec.edu.monster.ui.viewmodels.RegistroViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// ------------------------------------------------------------------ mapa de rutas

private const val SITIO = "https://viajecitos.example/"

/** assets/mapa_rutas.html (Leaflet + OpenStreetMap + OSRM) en un WebView; la app le pasa ciudades, rutas y ubicación. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapaScreen(alBuscar: (String, String) -> Unit, alVolver: () -> Unit, vm: MapaViewModel = viewModel()) {
    val context = LocalContext.current
    var permiso by remember { mutableStateOf<Boolean?>(null) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permiso = it }
    LaunchedEffect(Unit) {
        vm.cargar()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) permiso = true
        else pedir.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    val ciudades = vm.ciudades
    if (ciudades == null || permiso == null) {
        Pantalla("Mapa de rutas", alVolver) { Error(vm.error); if (vm.error == null) Cargando() else Boton("Reintentar", vm::cargar) }
        return
    }
    val html = remember(ciudades, permiso) { paginaMapa(context, ciudades, vm.rutas, if (permiso == true) ubicacion(context) else null) }
    Pantalla("Mapa de rutas", alVolver, desplazable = false) {
        Nota("Toca una ruta para buscar sus vuelos.")
        AndroidView(factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url.toString()
                        if (!url.startsWith(SITIO + "buscar/")) return false
                        val partes = url.trimEnd('/').split('/')
                        alBuscar(partes[partes.size - 2], partes.last())
                        return true
                    }
                }
                loadDataWithBaseURL(SITIO, html, "text/html", "UTF-8", null)
            }
        }, modifier = Modifier.fillMaxWidth().weight(1f))
    }
}

private fun paginaMapa(context: Context, ciudades: List<CiudadData>, rutas: List<RutaData>, punto: Pair<Double, Double>?): String {
    val c = JSONArray(ciudades.map {
        JSONObject().put("codigo", it.codigo).put("nombre", it.nombre).put("pais", it.pais).put("aeropuerto", it.aeropuerto)
            .put("latitud", it.latitud).put("longitud", it.longitud)
    })
    val r = JSONArray(rutas.map {
        JSONObject().put("origen", it.origen).put("destino", it.destino).put("distanciaKm", it.distanciaKm).put("minutosVuelo", it.minutosVuelo)
            .put("valorDesde", it.valorDesde.toDouble()).put("proximaSalida", it.proximaSalida)
    })
    // Se escapa < para que los datos no puedan cerrar la etiqueta script.
    val datos = { a: JSONArray -> a.toString().replace("<", "\\u003c") }
    val llamada = "iniciar(${datos(c)},${datos(r)},${punto?.first ?: "null"},${punto?.second ?: "null"},function(o,d){location.href='${SITIO}buscar/'+o+'/'+d})"
    val base = context.assets.open("mapa_rutas.html").bufferedReader().use { it.readText() }
    return base.replace("</body>", "<script>$llamada</script></body>")
}

@SuppressLint("MissingPermission")
private fun ubicacion(context: Context): Pair<Double, Double>? = try {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .firstNotNullOfOrNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }?.let { it.latitude to it.longitude }
} catch (e: SecurityException) {
    null // sin ubicación: el mapa parte del centro de Quito o pide marcar un punto
}

// ------------------------------------------------------------------ cambio de moneda

@Composable
fun MonedaScreen(alVolver: () -> Unit, vm: MonedaViewModel = viewModel()) {
    Pantalla("Cambio de moneda", alVolver) {
        Tarjeta {
            Campo("Monto", vm.monto, { vm.monto = it }, teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            Selector("De", vm.monedas, vm.origen, { it }, { vm.origen = it })
            Selector("Convertir a", vm.monedas, vm.moneda, { it }, { vm.moneda = it })
            Boton("Convertir", vm::convertir, ocupado = vm.ocupado)
            Error(vm.error)
            vm.resultado?.let { Text(it, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Verde) }
            Nota(vm.detalle)
        }
    }
}

// ------------------------------------------------------------------ pago en efectivo (caja)

/** Orden de pago en efectivo y caja de Viajecitos SA: busca la orden, cobra el monto recibido y muestra el vuelto. */
@Composable
fun CajaScreen(codigoInicial: String?, alFactura: (Int) -> Unit, alVolver: () -> Unit, vm: CajaViewModel = viewModel()) {
    LaunchedEffect(codigoInicial) { vm.abrir(codigoInicial) }
    Pantalla("Caja: pago en efectivo", alVolver) {
        Tarjeta {
            Nota("Al comprar con \"Efectivo en caja\" recibes una orden EF-XXXXXXXX que reserva tus asientos 24 horas. Se paga aquí, en la moneda de la compra.")
            Campo("Código de la orden", vm.codigo, { vm.codigo = it })
            Boton("Buscar orden", vm::buscar, ocupado = vm.ocupado && vm.orden == null, primario = vm.orden == null)
        }
        Error(vm.error)
        vm.orden?.let { o ->
            Tarjeta {
                Titulo("Orden ${o.codigoPago}")
                Fila("A pagar", dinero(o.importeMoneda, o.moneda), Verde)
                if (o.moneda != "USD") Nota("Equivale a ${dinero(o.importe)} (1 USD = ${o.tasaCambio.stripTrailingZeros().toPlainString()} ${o.moneda})")
                Nota("Compra #${o.idCompra} · ${o.pasajero}")
                Nota(o.vuelos)
                Nota("Estado: ${o.estado} · vence ${fechaHora(o.expira)}")
                Nota(o.mensaje, if (o.estado == "PENDIENTE") Gris else Rojo)
                if (o.estado == "PENDIENTE") {
                    Campo("Monto recibido (${o.moneda})", vm.recibido, { vm.recibido = it }, teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Boton("Cobrar", vm::cobrar, ocupado = vm.ocupado)
                }
            }
        }
        vm.pago?.let { p ->
            Tarjeta {
                Titulo("Pago registrado")
                Nota(p.mensaje)
                Fila("Recibido", dinero(p.recibido, p.moneda))
                Fila("A pagar", dinero(p.importeMoneda, p.moneda))
                Fila("Vuelto", dinero(p.vuelto, p.moneda), Verde)
                Nota("Factura ${p.numeroFactura} · referencia ${p.referencia}")
                Boton("Ver factura", { alFactura(p.idCompra) })
            }
        }
    }
}

// ------------------------------------------------------------------ registro (log)

/** Registro de pagos hechos (compras y pagos QR) y conversiones de moneda, con la moneda y la tasa usadas. */
@Composable
fun RegistroScreen(alConvertir: () -> Unit, alVolver: () -> Unit, vm: RegistroViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.cargar() }
    Pantalla("Registro", alVolver) {
        Nota("Tus compras, pagos con código QR y conversiones de moneda, de la más reciente a la más antigua.")
        Boton("Convertir moneda", alConvertir, primario = false)
        Boton("Actualizar", vm::cargar, ocupado = vm.ocupado, primario = false)
        Error(vm.error)
        val lista = vm.registro
        when {
            lista == null -> if (vm.ocupado) Cargando()
            lista.isEmpty() -> Nota("Todavía no hay pagos ni conversiones registrados.")
            else -> lista.forEach { r ->
                Tarjeta {
                    Fila(r.tipo, dinero(r.importeMoneda, r.moneda), if (r.estado == "ANULADA") Rojo else Verde)
                    Nota(r.detalle)
                    val usd = r.importeUsd?.let { " · ${dinero(it)}" } ?: ""
                    val tasa = r.tasaCambio?.let { " · tasa ${it.stripTrailingZeros().toPlainString()}" } ?: ""
                    Nota("${fechaHora(r.fecha)}$usd$tasa · ${r.estado}")
                    Nota(r.referencia)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ pagos QR

/** Escaneo de un QR (cámara, galería o texto) e historial de pagos. */
@Composable
fun PagosQrScreen(alAbrir: (String) -> Unit, alVolver: () -> Unit, vm: PagosQrViewModel = viewModel()) {
    val context = LocalContext.current
    var aviso by remember { mutableStateOf<String?>(null) }
    val escaner = rememberLauncherForActivityResult(ScanContract()) { r -> r.contents?.let(alAbrir) }
    val alcance = androidx.compose.runtime.rememberCoroutineScope()
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) alcance.launch {
            val texto = withContext(Dispatchers.Default) { leerQr(context, uri) }
            if (texto == null) aviso = "No se encontró un código QR. Procura que salga completo y enfocado." else alAbrir(texto)
        }
    }
    LaunchedEffect(Unit) { vm.cargar() }
    Pantalla("Pagos QR", alVolver) {
        Tarjeta {
            Titulo("Escanear un código")
            Boton("Escanear con la cámara", {
                escaner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt("Apunta al código QR del cobro").setBeepEnabled(false).setOrientationLocked(false))
            })
            Boton("Elegir imagen del QR", { galeria.launch("image/*") }, primario = false)
            Campo("O pega el contenido del código", vm.contenido, { vm.contenido = it })
            Boton("Buscar cobro", { if (vm.contenido.isBlank()) aviso = "Escanea un código o pega su contenido." else alAbrir(vm.contenido.trim()) }, primario = false)
            Error(aviso)
        }
        Titulo("Historial de pagos")
        Error(vm.error)
        val pagos = vm.pagos
        when {
            pagos == null -> if (vm.ocupado) Cargando()
            pagos.isEmpty() -> Nota("Aún no has pagado con QR.")
            else -> pagos.forEach { p ->
                Tarjeta {
                    Fila(p.concepto, dinero(p.importe), Verde)
                    Nota("${fechaHora(p.fecha)}, billetera ${p.billetera}")
                    Nota(p.referencia)
                }
            }
        }
    }
}

/** Lee el QR de una imagen de la galería con ZXing. */
private fun leerQr(context: Context, uri: Uri): String? {
    val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
    var escala = 1
    while (opciones.outWidth / escala > 1600 || opciones.outHeight / escala > 1600) escala *= 2
    val imagen = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = escala })
    } ?: return null
    val pixeles = IntArray(imagen.width * imagen.height)
    imagen.getPixels(pixeles, 0, imagen.width, 0, 0, imagen.width, imagen.height)
    return try {
        MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(imagen.width, imagen.height, pixeles))),
            mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE))).text
    } catch (e: NotFoundException) {
        null
    }
}

/** Muestra el QR del cobro, espera el pago y permite pagarlo con una billetera. */
@Composable
fun CobroQrScreen(contenido: String, alPagado: (Int?) -> Unit, alVolver: () -> Unit, vm: CobroQrViewModel = viewModel()) {
    LaunchedEffect(contenido) { vm.cargar(contenido) }
    LaunchedEffect(vm.estado) { if (vm.estado == "PAGADO") alPagado(vm.idCompra()) }
    Pantalla("Pago con código QR", alVolver) {
        val cobro = vm.cobro
        Error(vm.error)
        if (cobro == null) {
            if (vm.ocupado) Cargando()
            return@Pantalla
        }
        if (cobro.codigo != 1) {
            Text(cobro.mensaje, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Rojo)
            return@Pantalla
        }
        Tarjeta {
            Nota("Pagas a ${cobro.beneficiario} por ${cobro.concepto?.lowercase()}")
            val enMoneda = cobro.moneda != null && cobro.moneda != "USD" && cobro.importeMoneda != null
            Text(if (enMoneda) dinero(cobro.importeMoneda, cobro.moneda!!) else dinero(cobro.importe), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Verde)
            if (enMoneda) Nota("Se debitan ${dinero(cobro.importe)} de tu billetera.")
            Nota("Tienes hasta las ${hora(cobro.expira)}.")
        }
        val qr = remember(cobro.token) { BarcodeEncoder().encodeBitmap("CONDOR|PAY|" + cobro.token, BarcodeFormat.QR_CODE, 600, 600) }
        Tarjeta {
            Box(Modifier.padding(8.dp).semantics { contentDescription = "Código QR del cobro" }, contentAlignment = Alignment.Center) {
                Image(qr.asImageBitmap(), contentDescription = null, modifier = Modifier.size(240.dp))
            }
        }
        if (vm.estado == "EXPIRADO") {
            Text("La reserva venció. Vuelve a comprar el vuelo.", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Rojo)
            return@Pantalla
        }
        Tarjeta {
            val b = vm.billetera
            if (b == null) Nota("No tienes billeteras registradas.")
            else Selector("Billetera", vm.billeteras, b, { "${it.numero}, saldo ${dinero(it.saldo)}" }, { vm.billetera = it })
            Boton("Pagar ${dinero(cobro.importe)}", vm::pagar, habilitado = b != null, ocupado = vm.ocupado)
        }
    }
}
