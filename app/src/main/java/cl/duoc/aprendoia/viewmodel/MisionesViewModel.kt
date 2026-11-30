package cl.duoc.aprendoia.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import cl.duoc.aprendoia.data.AprendoIARepository
import cl.duoc.aprendoia.model.PerfilRol
import cl.duoc.aprendoia.model.PuntoInteres

class MisionesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AprendoIARepository.getInstance(application)

    var filtroCategoria by mutableStateOf("Todas")
    var operacionEnProgreso by mutableStateOf(false)
    var mensajeOperacion by mutableStateOf<String?>(null)

    val perfilRol: PerfilRol
        get() = repository.perfilRolActual

    val puntosSantiago: List<PuntoInteres>
        get() = repository.puntosSantiago

    val videoQREscaneado
        get() = repository.videoQREscaneado

    val misionesFiltradas: List<PuntoInteres>
        get() = if (filtroCategoria == "Todas") {
            repository.puntosSantiago
        } else {
            repository.puntosSantiago.filter { it.categoriaIA.equals(filtroCategoria, ignoreCase = true) }
        }

    fun onFiltroCategoriaChange(cat: String) {
        filtroCategoria = cat
    }

    fun seleccionarPunto(punto: PuntoInteres) {
        repository.seleccionarPunto(punto)
    }

    fun registrarSelfie(puntoId: Int, bitmap: Bitmap? = null) {
        repository.registrarSelfie(puntoId, null)
    }

    fun procesarContenidoQR(rawText: String, puntoId: Int? = null): Boolean {
        return repository.procesarContenidoQR(rawText, puntoId)
    }

    fun actualizarPunto(
        punto: PuntoInteres,
        nuevoNombre: String,
        nuevaComuna: String,
        nuevaCategoria: String,
        nuevaDescripcion: String,
        onResultado: (Boolean, String?) -> Unit
    ) {
        operacionEnProgreso = true
        val actualizado = punto.copy(
            nombre = nuevoNombre.trim(),
            comuna = nuevaComuna.trim(),
            categoriaIA = nuevaCategoria.trim(),
            descripcion = nuevaDescripcion.trim()
        )
        repository.actualizarPuntoBackend(actualizado) { ok, err ->
            operacionEnProgreso = false
            mensajeOperacion = if (ok) "Punto actualizado" else err
            onResultado(ok, err)
        }
    }

    fun actualizarCapsulaEducativa(
        punto: PuntoInteres,
        nuevaCategoriaIA: String,
        nuevoVideoTitulo: String,
        nuevoVideoTema: String,
        nuevaUrlVideo: String,
        onResultado: (Boolean, String?) -> Unit
    ) {
        operacionEnProgreso = true
        val actualizado = punto.copy(
            categoriaIA = nuevaCategoriaIA.trim(),
            videoTitulo = nuevoVideoTitulo.trim(),
            videoTema = nuevoVideoTema.trim(),
            urlVideo = nuevaUrlVideo.trim()
        )
        repository.actualizarPuntoBackend(actualizado) { ok, err ->
            operacionEnProgreso = false
            mensajeOperacion = if (ok) "Cápsula actualizada" else err
            onResultado(ok, err)
        }
    }

    fun eliminarPunto(puntoId: Int, onResultado: (Boolean, String?) -> Unit) {
        operacionEnProgreso = true
        repository.eliminarPuntoBackend(puntoId) { ok, err ->
            operacionEnProgreso = false
            mensajeOperacion = if (ok) "Punto eliminado" else err
            onResultado(ok, err)
        }
    }

    fun limpiarEstadoQR() {
        repository.limpiarEstadoQR()
    }
}
