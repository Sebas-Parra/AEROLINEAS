package ec.edu.monster.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ec.edu.monster.services.CondorService
import ec.edu.monster.services.Sesion

class LoginViewModel : BaseViewModel() {

    var usuario by mutableStateOf("")
    var clave by mutableStateOf("")

    fun entrar(alEntrar: () -> Unit) {
        if (usuario.isBlank() || clave.isEmpty()) {
            error = "Escribe tu usuario y tu contraseña."
            return
        }
        ejecutar {
            val s = CondorService.login(usuario.trim(), clave)
            if (s.codigo != 1) {
                error = s.mensaje
            } else {
                Sesion.datos = s
                clave = ""
                alEntrar()
            }
        }
    }
}
