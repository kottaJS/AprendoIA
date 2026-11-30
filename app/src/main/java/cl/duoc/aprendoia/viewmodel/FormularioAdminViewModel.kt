package cl.duoc.aprendoia.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import cl.duoc.aprendoia.data.AprendoIARepository
import cl.duoc.aprendoia.model.PuntoInteres
import cl.duoc.aprendoia.util.Validadores
import java.util.Locale

class FormularioAdminViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AprendoIARepository.getInstance(application)

    var formNombre by mutableStateOf("")
    var formComuna by mutableStateOf("Santiago Centro")
    var formCategoria by mutableStateOf("Visión Artificial")
    var formLatitud by mutableStateOf("-33.4475")
    var formLongitud by mutableStateOf("-70.6558")
    var formDescripcion by mutableStateOf("")
    var formUrlVideo by mutableStateOf("https://www.youtube.com/watch?v=aircAruvnKk")
    var formVideoTitulo by mutableStateOf("")
    var guardando by mutableStateOf(false)

    var formErrorNombre by mutableStateOf<String?>(null)
    var formErrorDescripcion by mutableStateOf<String?>(null)
    var formErrorCoordenadas by mutableStateOf<String?>(null)
    var formErrorGeneral by mutableStateOf<String?>(null)
    var formExitoMensaje by mutableStateOf<String?>(null)

    fun actualizarCoordenadasGps(lat: Double, lon: Double) {
        formLatitud = String.format(Locale.US, "%.5f", lat)
        formLongitud = String.format(Locale.US, "%.5f", lon)
        formErrorCoordenadas = null
        formExitoMensaje = "Coordenadas GPS obtenidas"
    }

    fun guardarPuntoTerreno(onExito: () -> Unit) {
        val validacion = Validadores.validarPuntoTerreno(formNombre, formDescripcion, formLatitud, formLongitud)
        formErrorNombre = validacion.errorNombre
        formErrorDescripcion = validacion.errorDescripcion
        formErrorCoordenadas = validacion.errorCoordenadas
        formExitoMensaje = null
        formErrorGeneral = null

        if (!validacion.esValido) return

        val lat = formLatitud.toDouble()
        val lon = formLongitud.toDouble()
        val nuevoId = (repository.puntosSantiago.maxOfOrNull { it.id } ?: 0) + 1
        val nuevoPunto = PuntoInteres(
            id = nuevoId,
            nombre = formNombre.trim(),
            descripcion = formDescripcion.trim(),
            comuna = formComuna.trim(),
            latitud = lat,
            longitud = lon,
            categoriaIA = formCategoria.trim(),
            puntosRecompensa = 10,
            codigoQR = "QR-SANTIAGO-$nuevoId",
            urlVideo = formUrlVideo.trim().ifBlank { "https://www.youtube.com/watch?v=aircAruvnKk" },
            videoTitulo = formVideoTitulo.trim().ifBlank { formNombre.trim() },
            videoTema = formCategoria.trim(),
            distanciaAprox = "100 m",
            esHitoTuristico = true
        )

        guardando = true
        repository.guardarPuntoTerrenoBackend(nuevoPunto) { exito, mensajeError ->
            guardando = false
            if (exito) {
                formNombre = ""
                formDescripcion = ""
                formVideoTitulo = ""
                formExitoMensaje = "Punto guardado exitosamente"
                onExito()
            } else {
                formErrorGeneral = mensajeError ?: "Error al guardar el punto en el servidor"
            }
        }
    }
}
