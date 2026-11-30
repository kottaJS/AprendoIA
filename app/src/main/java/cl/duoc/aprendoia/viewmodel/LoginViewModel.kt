package cl.duoc.aprendoia.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import cl.duoc.aprendoia.data.AprendoIARepository
import cl.duoc.aprendoia.util.Validadores

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AprendoIARepository.getInstance(application)

    var emailOrAlias by mutableStateOf("")
    var password by mutableStateOf("")
    var passwordVisible by mutableStateOf(false)
    var cargando by mutableStateOf(false)
    var errorMensaje by mutableStateOf<String?>(null)

    fun onEmailChange(valor: String) {
        emailOrAlias = valor
        errorMensaje = null
    }

    fun onPasswordChange(valor: String) {
        password = valor
        errorMensaje = null
    }

    fun togglePasswordVisibility() {
        passwordVisible = !passwordVisible
    }

    fun autenticar(onExito: () -> Unit) {
        val errorLocal = Validadores.validarLogin(emailOrAlias, password)
        if (errorLocal != null) {
            errorMensaje = errorLocal
            return
        }

        cargando = true
        errorMensaje = null
        repository.iniciarSesionBackend(emailOrAlias, password) { exito, mensajeError ->
            cargando = false
            if (exito) {
                onExito()
            } else {
                errorMensaje = mensajeError ?: "Credenciales incorrectas"
            }
        }
    }
}
