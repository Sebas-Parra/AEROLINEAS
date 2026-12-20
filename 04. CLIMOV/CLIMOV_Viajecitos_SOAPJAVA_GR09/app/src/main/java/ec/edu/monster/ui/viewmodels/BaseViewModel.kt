package ec.edu.monster.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ec.edu.monster.services.CondorException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Avisa a la navegación que la sesión venció para volver al inicio de sesión. */
object Eventos {
    val sesionVencida = MutableStateFlow(false)
}

/** Estado común: ocupado mientras espera al servidor y el mensaje de error para el usuario. */
open class BaseViewModel : ViewModel() {

    var ocupado by mutableStateOf(false)
        protected set
    var error by mutableStateOf<String?>(null)

    protected fun ejecutar(bloque: suspend () -> Unit): Job = viewModelScope.launch {
        ocupado = true
        error = null
        try {
            bloque()
        } catch (e: CondorException) {
            error = e.message
            if (e.sesionVencida) Eventos.sesionVencida.value = true
        } catch (e: Exception) {
            error = "Error inesperado: ${e.message}"
        } finally {
            ocupado = false
        }
    }
}
