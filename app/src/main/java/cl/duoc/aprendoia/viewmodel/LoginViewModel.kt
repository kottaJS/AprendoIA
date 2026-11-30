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

    // Estado del diálogo de recuperación de contraseña
    var recEmailOrAlias by mutableStateOf("")
    var recNuevaPassword by mutableStateOf("")
    var recConfirmarPassword by mutableStateOf("")
    var recCargando by mutableStateOf(false)
    var recError by mutableStateOf<String?>(null)
    var recExito by mutableStateOf<String?>(null)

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

    fun prepararRecuperacion() {
        recEmailOrAlias = emailOrAlias
        recNuevaPassword = ""
        recConfirmarPassword = ""
        recError = null
        recExito = null
    }

    fun recuperarPassword() {
        val error = Validadores.validarRecuperarPassword(recEmailOrAlias, recNuevaPassword, recConfirmarPassword)
        if (error != null) {
            recError = error
            recExito = null
            return
        }

        recCargando = true
        recError = null
        recExito = null
        repository.recuperarPasswordBackend(recEmailOrAlias, recNuevaPassword) { exito, mensaje ->
            recCargando = false
            if (exito) {
                recExito = mensaje ?: "Contraseña actualizada correctamente"
                emailOrAlias = recEmailOrAlias
                password = recNuevaPassword
            } else {
                recError = mensaje ?: "No se pudo actualizar la contraseña"
            }
        }
    }
}
