package cl.duoc.aprendoia.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import cl.duoc.aprendoia.data.AprendoIARepository
import cl.duoc.aprendoia.util.Validadores

class RegistroJugadorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AprendoIARepository.getInstance(application)

    var nombre by mutableStateOf("")
    var email by mutableStateOf("")
    var telefono by mutableStateOf("")
    var password by mutableStateOf("")
    var direccion by mutableStateOf("")
    var avatarSeleccionado by mutableStateOf("avatar_1")
    var passwordVisible by mutableStateOf(false)
    var cargando by mutableStateOf(false)

    var errorNombre by mutableStateOf<String?>(null)
    var errorEmail by mutableStateOf<String?>(null)
    var errorPassword by mutableStateOf<String?>(null)
    var errorGeneral by mutableStateOf<String?>(null)

    fun onNombreChange(valor: String) {
        nombre = valor
        errorNombre = null
        errorGeneral = null
    }

    fun onEmailChange(valor: String) {
        email = valor
        errorEmail = null
        errorGeneral = null
    }

    fun onTelefonoChange(valor: String) {
        telefono = valor
    }

    fun onPasswordChange(valor: String) {
        password = valor
        errorPassword = null
        errorGeneral = null
    }

    fun onDireccionChange(valor: String) {
        direccion = valor
    }

    fun onAvatarChange(valor: String) {
        avatarSeleccionado = valor
    }

    fun togglePasswordVisibility() {
        passwordVisible = !passwordVisible
    }

    fun registrar(onExito: () -> Unit) {
        val validacion = Validadores.validarRegistro(nombre, email, password)
        errorNombre = validacion.errorNombre
        errorEmail = validacion.errorEmail
        errorPassword = validacion.errorPassword
        if (!validacion.esValido) return

        cargando = true
        errorGeneral = null
        repository.registrarJugadorBackend(
            nombre = nombre.trim(),
            email = email.trim(),
            telefono = telefono.trim().ifBlank { "+56 9 1234 5678" },
            clave = password.trim(),
            direccion = direccion.trim().ifBlank { "Santiago Centro" },
            avatar = avatarSeleccionado
        ) { exito, mensajeError ->
            cargando = false
            if (exito) {
                onExito()
            } else {
                errorGeneral = mensajeError ?: "No se pudo registrar el usuario."
            }
        }
    }
}
