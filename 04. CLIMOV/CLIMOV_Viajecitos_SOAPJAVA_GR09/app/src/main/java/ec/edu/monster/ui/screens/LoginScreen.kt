package ec.edu.monster.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ec.edu.monster.R
import ec.edu.monster.services.Sesion
import ec.edu.monster.ui.components.Boton
import ec.edu.monster.ui.components.Campo
import ec.edu.monster.ui.components.Error
import ec.edu.monster.ui.components.Nota
import ec.edu.monster.ui.theme.Fondo
import ec.edu.monster.ui.theme.Marino
import ec.edu.monster.ui.viewmodels.LoginViewModel

@Composable
fun LoginScreen(alEntrar: () -> Unit, vm: LoginViewModel = viewModel()) {
    val context = LocalContext.current
    var opciones by remember { mutableStateOf(false) }
    var servidor by remember { mutableStateOf(Sesion.servidor) }
    Column(Modifier.fillMaxSize().background(Fondo).verticalScroll(rememberScrollState()).imePadding()) {
        Image(painterResource(R.drawable.hero), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(230.dp))
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Viajecitos SA", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Marino)
            Nota("Inicia sesión para comprar tus vuelos con Aerolíneas Cóndor.")
            Campo("Usuario", vm.usuario, { vm.usuario = it })
            Campo("Contraseña", vm.clave, { vm.clave = it }, oculto = true, teclado = KeyboardOptions(keyboardType = KeyboardType.Password))
            Error(vm.error)
            Boton("Iniciar sesión", { vm.entrar(alEntrar) }, ocupado = vm.ocupado)
            TextButton(onClick = { opciones = !opciones }) { Text(if (opciones) "Ocultar servidor" else "Servidor: ${Sesion.servidor}") }
            if (opciones) {
                Campo("Dirección del servidor SOAP", servidor, { servidor = it }, teclado = KeyboardOptions(keyboardType = KeyboardType.Uri))
                Nota("En el emulador la PC es 10.0.2.2. En un celular usa la IP de la PC, por ejemplo http://192.168.1.10:8080/WS_Condor_SOAPJAVA_GR09")
                Boton("Guardar servidor", { Sesion.cambiarServidor(context, servidor); opciones = false }, primario = false)
            }
        }
    }
}
