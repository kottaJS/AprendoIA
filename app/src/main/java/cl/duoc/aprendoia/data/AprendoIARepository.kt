package cl.duoc.aprendoia.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.duoc.aprendoia.model.HistorialItem
import cl.duoc.aprendoia.model.NotificacionItem
import cl.duoc.aprendoia.model.PerfilRol
import cl.duoc.aprendoia.model.PuntoInteres
import cl.duoc.aprendoia.model.Usuario
import cl.duoc.aprendoia.model.VideoIA
import cl.duoc.aprendoia.network.RetrofitClient
import cl.duoc.aprendoia.network.dto.ActualizarPuntajeRequestDto
import cl.duoc.aprendoia.network.dto.LoginRequestDto
import cl.duoc.aprendoia.network.dto.PuntoInteresDto
import cl.duoc.aprendoia.network.dto.RecuperarPasswordRequestDto
import cl.duoc.aprendoia.network.dto.UsuarioDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Repositorio central de Aprendo IA.
 * Gestiona la conexión obligatoria con el microservicio Spring Boot vía Retrofit,
 * la API externa de clima (Open-Meteo) y el caché local SQLite.
 */
class AprendoIARepository private constructor(context: Context) {

    private val dbHelper = AprendoIADbHelper(context.applicationContext)

    // Estado de conectividad estricta con el Backend Spring Boot
    var backendConectado by mutableStateOf(false)
        private set
    var verificandoBackend by mutableStateOf(true)
        private set
    var errorConexionBackend by mutableStateOf<String?>(null)
        private set
    var detalleTecnicoError by mutableStateOf<String?>(null)
        private set
    var urlServidorActual by mutableStateOf(RetrofitClient.urlBaseActual)
        private set

    // Listas observables desde el Backend
    val usuarios = mutableStateListOf<Usuario>()
    val rankingUsuarios = mutableStateListOf<Usuario>()
    val puntosSantiago = mutableStateListOf<PuntoInteres>()

    // Usuario autenticado y jerarquía POO de privilegios (4 roles)
    var usuarioActual by mutableStateOf<Usuario?>(null)
        private set
    val perfilRolActual: PerfilRol
        get() = PerfilRol.desdeRol(usuarioActual?.rol)
    var estaAutenticado by mutableStateOf(false)
        private set

    // Historial y Notificaciones
    val historial = mutableStateListOf<HistorialItem>()
    val notificaciones = mutableStateListOf<NotificacionItem>()

    // Punto de interés seleccionado globalmente
    var puntoSeleccionado by mutableStateOf<PuntoInteres?>(null)

    // Estado del último escaneo QR
    var videoQREscaneado by mutableStateOf<VideoIA?>(null)
    var mensajeErrorQR by mutableStateOf<String?>(null)
    var mensajeExitoQR by mutableStateOf<String?>(null)

    // Estado de sincronización y clima externo
    var sincronizando by mutableStateOf(false)
    var climaActual by mutableStateOf("Santiago: Consultando clima...")
    var estadoConexionBackend by mutableStateOf("Conectando al servidor...")

    init {
        recargarNotificaciones()
        verificarYSincronizarBackend()
    }

    // =========================================================================
    // CONEXIÓN ESTRICTA Y SINCRONIZACIÓN CON BACKEND SPRING BOOT
    // =========================================================================
    fun verificarYSincronizarBackend(onResultado: (Boolean, String) -> Unit = { _, _ -> }) {
        urlServidorActual = RetrofitClient.urlBaseActual
        verificandoBackend = !backendConectado
        sincronizando = true
        errorConexionBackend = null

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val respPuntos = RetrofitClient.backendApi.obtenerPuntos()
                val respUsuarios = RetrofitClient.backendApi.obtenerUsuarios()

                if (respPuntos.isSuccessful && respPuntos.body()?.exito == true) {
                    val puntosRemotos = respPuntos.body()?.datos.orEmpty().map { it.aModelo() }
                    val usuariosRemotos = if (respUsuarios.isSuccessful && respUsuarios.body()?.exito == true) {
                        respUsuarios.body()?.datos.orEmpty().map { it.aModelo() }
                    } else {
                        emptyList()
                    }

                    puntosRemotos.forEach { dbHelper.insertarPunto(it) }

                    withContext(Dispatchers.Main) {
                        puntosSantiago.clear()
                        puntosSantiago.addAll(puntosRemotos)
                        puntoSeleccionado = puntosSantiago.firstOrNull { it.id == puntoSeleccionado?.id }
                            ?: puntosSantiago.firstOrNull { it.nombre.contains("Moneda", ignoreCase = true) }
                            ?: puntosSantiago.firstOrNull()

                        if (usuariosRemotos.isNotEmpty()) {
                            actualizarListasUsuarios(usuariosRemotos)
                            usuarioActual?.let { actual ->
                                usuarioActual = usuariosRemotos.firstOrNull {
                                    it.id == actual.id || it.email.equals(actual.email, ignoreCase = true)
                                } ?: actual
                            }
                        }

                        backendConectado = true
                        verificandoBackend = false
                        sincronizando = false
                        errorConexionBackend = null
                        detalleTecnicoError = null
                        estadoConexionBackend = "Conectado"
                        onResultado(true, "Conectado al Backend")
                    }

                    consultarClimaExterno()
                } else {
                    val codigo = respPuntos.code()
                    withContext(Dispatchers.Main) {
                        marcarDesconexionBackend("HTTP $codigo")
                        onResultado(false, "Error de servidor ($codigo)")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage ?: e.javaClass.simpleName)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
    }

    private fun actualizarListasUsuarios(lista: List<Usuario>) {
        usuarios.clear()
        usuarios.addAll(lista)
        rankingUsuarios.clear()
        rankingUsuarios.addAll(lista.sortedByDescending { it.puntaje })
    }

    private fun marcarDesconexionBackend(detalle: String?) {
        backendConectado = false
        verificandoBackend = false
        sincronizando = false
        errorConexionBackend = "No se puede usar la aplicación en este momento porque no hay conexión con el servidor. Verifica tu conexión e intenta nuevamente."
        detalleTecnicoError = detalle
        estadoConexionBackend = "Sin conexión"
    }

    fun recargarUsuarios() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.obtenerUsuarios()
                if (resp.isSuccessful && resp.body()?.exito == true) {
                    val remotos = resp.body()?.datos.orEmpty().map { it.aModelo() }
                    withContext(Dispatchers.Main) { actualizarListasUsuarios(remotos) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { marcarDesconexionBackend(e.localizedMessage) }
            }
        }
    }

    fun recargarPuntos() {
        verificarYSincronizarBackend()
    }

    fun recargarHistorial() {
        historial.clear()
        usuarioActual?.id?.let { uId ->
            historial.addAll(dbHelper.obtenerHistorialPorUsuario(uId))
        }
    }

    fun recargarNotificaciones() {
        notificaciones.clear()
        notificaciones.addAll(dbHelper.obtenerTodasLasNotificaciones())
    }

    fun seleccionarPunto(punto: PuntoInteres?) {
        puntoSeleccionado = punto
    }

    // =========================================================================
    // AUTENTICACIÓN, REGISTRO, RECUPERACIÓN DE CLAVE Y PERFIL
    // =========================================================================
    fun iniciarSesionBackend(
        emailOrAlias: String,
        clave: String,
        onResultado: (Boolean, String?) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.login(
                    LoginRequestDto(emailOrAlias.trim(), clave.trim())
                )
                if (resp.isSuccessful && resp.body()?.exito == true && resp.body()?.datos != null) {
                    val usuarioRemoto = resp.body()!!.datos!!.aModelo()
                    dbHelper.guardarOActualizarUsuario(usuarioRemoto)
                    withContext(Dispatchers.Main) {
                        iniciarSesionDirecto(usuarioRemoto)
                        onResultado(true, null)
                    }
                } else {
                    val mensajeError = extraerMensajeErrorHttp(
                        resp.errorBody()?.string(),
                        resp.body()?.mensaje ?: "Credenciales inválidas. Verifica correo/alias y clave"
                    )
                    withContext(Dispatchers.Main) { onResultado(false, mensajeError) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
    }

    fun iniciarSesionDirecto(usuario: Usuario) {
        usuarioActual = usuario
        estaAutenticado = true
        recargarHistorial()
        verificarYSincronizarBackend()
    }

    fun cerrarSesion() {
        usuarioActual = null
        estaAutenticado = false
        historial.clear()
        videoQREscaneado = null
    }

    fun registrarJugadorBackend(
        nombre: String,
        email: String,
        telefono: String,
        clave: String,
        direccion: String,
        avatar: String,
        onResultado: (Boolean, String?) -> Unit
    ) {
        if (nombre.isBlank() || email.isBlank() || clave.isBlank()) {
            onResultado(false, "Completa todos los campos obligatorios")
            return
        }

        val dto = UsuarioDto(
            email = email.trim(),
            nombre = nombre.trim(),
            alias = nombre.trim().substringBefore(" "),
            password = clave.trim(),
            telefono = telefono.trim().ifBlank { "+56 9 1234 5678" },
            direccion = direccion.trim().ifBlank { "Santiago Centro" },
            avatar = avatar,
            rol = "Cliente",
            puntaje = 0,
            qrEncontrados = 0
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.registrarUsuario(dto)
                if (resp.isSuccessful && resp.body()?.exito == true && resp.body()?.datos != null) {
                    val registrado = resp.body()!!.datos!!.aModelo()
                    dbHelper.guardarOActualizarUsuario(registrado)
                    withContext(Dispatchers.Main) {
                        iniciarSesionDirecto(registrado)
                        onResultado(true, null)
                    }
                } else {
                    val msg = extraerMensajeErrorHttp(
                        resp.errorBody()?.string(),
                        "No se pudo registrar el usuario"
                    )
                    withContext(Dispatchers.Main) { onResultado(false, msg) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
    }

    fun recuperarPasswordBackend(
        emailOrAlias: String,
        nuevaPassword: String,
        onResultado: (Boolean, String?) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.recuperarPassword(
                    RecuperarPasswordRequestDto(emailOrAlias.trim(), nuevaPassword.trim())
                )
                if (resp.isSuccessful && resp.body()?.exito == true) {
                    withContext(Dispatchers.Main) {
                        onResultado(true, resp.body()?.mensaje ?: "Contraseña actualizada correctamente")
                    }
                } else {
                    val msg = extraerMensajeErrorHttp(
                        resp.errorBody()?.string(),
                        "No se encontró la cuenta asociada"
                    )
                    withContext(Dispatchers.Main) { onResultado(false, msg) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
    }

    fun actualizarPerfil(
        nombre: String,
        email: String,
        telefono: String,
        direccion: String,
        avatar: String,
        onResultado: (Boolean, String?) -> Unit = { _, _ -> }
    ): Boolean {
        val actual = usuarioActual ?: return false
        val dto = UsuarioDto(
            id = actual.id.toLong(),
            email = email.trim(),
            nombre = nombre.trim(),
            alias = actual.alias,
            telefono = telefono.trim(),
            direccion = direccion.trim(),
            avatar = avatar,
            rol = actual.rol,
            puntaje = actual.puntaje,
            qrEncontrados = actual.qrEncontrados
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.actualizarPerfil(actual.id.toLong(), dto)
                if (resp.isSuccessful && resp.body()?.exito == true && resp.body()?.datos != null) {
                    val actualizado = resp.body()!!.datos!!.aModelo()
                    dbHelper.guardarOActualizarUsuario(actualizado)
                    withContext(Dispatchers.Main) {
                        usuarioActual = actualizado
                        val idx = usuarios.indexOfFirst { it.id == actualizado.id }
                        if (idx >= 0) usuarios[idx] = actualizado
                        rankingUsuarios.clear()
                        rankingUsuarios.addAll(usuarios.sortedByDescending { it.puntaje })
                        onResultado(true, null)
                    }
                } else {
                    val msg = extraerMensajeErrorHttp(resp.errorBody()?.string(), "No se pudo actualizar el perfil")
                    withContext(Dispatchers.Main) { onResultado(false, msg) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
        return true
    }

    fun eliminarJugador(usuarioId: Int): Boolean {
        if (!perfilRolActual.puedeEditarYEliminarPuntos()) return false
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.eliminarUsuario(usuarioId.toLong())
                if (resp.isSuccessful) {
                    dbHelper.eliminarUsuario(usuarioId)
                    withContext(Dispatchers.Main) {
                        usuarios.removeAll { it.id == usuarioId }
                        rankingUsuarios.removeAll { it.id == usuarioId }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { marcarDesconexionBackend(e.localizedMessage) }
            }
        }
        return true
    }

    // =========================================================================
    // PROCESAMIENTO QR, SELFIES Y RECOMPENSAS
    // =========================================================================
    fun procesarContenidoQR(rawText: String, puntoIdSugerido: Int? = null): Boolean {
        mensajeErrorQR = null
        mensajeExitoQR = null

        val uId = usuarioActual?.id ?: return false
        val puntoEncontrado = resolverPuntoDesdeQR(rawText.trim(), puntoIdSugerido)
        if (puntoEncontrado == null) {
            mensajeErrorQR = "Código QR no reconocido en la red de Santiago"
            return false
        }

        puntoSeleccionado = puntoEncontrado
        videoQREscaneado = VideoIA(
            titulo = puntoEncontrado.videoTitulo.ifBlank { puntoEncontrado.nombre },
            descripcion = puntoEncontrado.descripcion,
            url = puntoEncontrado.urlVideo
        )

        if (puntoEncontrado.completada) {
            mensajeExitoQR = "¡Ya habías descubierto este punto! Puedes volver a ver el video."
        } else {
            val puntosGanados = puntoEncontrado.puntosRecompensa
            dbHelper.registrarDescubrimiento(uId, puntoEncontrado.id, puntosGanados = puntosGanados)
            sincronizarCompletitudConBackend(puntoEncontrado, uId, puntosGanados, esSelfie = false)
            recargarHistorial()
            mensajeExitoQR = "¡QR validado con éxito! (+$puntosGanados puntos)"
        }
        return true
    }

    private fun resolverPuntoDesdeQR(texto: String, puntoIdSugerido: Int?): PuntoInteres? {
        val porCodigo = puntosSantiago.firstOrNull { it.codigoQR.equals(texto, ignoreCase = true) }
        if (porCodigo != null) return porCodigo

        return try {
            val json = JSONObject(texto)
            val titulo = json.optString("titulo").ifBlank {
                json.optString("lugar").ifBlank { json.optString("nombre", "") }
            }
            puntosSantiago.firstOrNull {
                (titulo.isNotBlank() && it.nombre.contains(titulo, ignoreCase = true)) ||
                (puntoIdSugerido != null && it.id == puntoIdSugerido)
            }
        } catch (_: Exception) {
            puntoIdSugerido?.let { id -> puntosSantiago.firstOrNull { it.id == id } }
        }
    }

    fun registrarSelfie(puntoId: Int, uriFoto: String?): Boolean {
        val uId = usuarioActual?.id ?: return false
        val punto = puntosSantiago.firstOrNull { it.id == puntoId } ?: return false

        dbHelper.registrarDescubrimiento(uId, puntoId, puntosGanados = 100, selfieTomada = true, selfieUri = uriFoto)
        sincronizarCompletitudConBackend(punto, uId, puntosGanados = 100, esSelfie = true)
        recargarHistorial()
        return true
    }

    private fun sincronizarCompletitudConBackend(
        punto: PuntoInteres,
        usuarioId: Int,
        puntosGanados: Int,
        esSelfie: Boolean
    ) {
        val idx = puntosSantiago.indexOfFirst { it.id == punto.id }
        if (idx >= 0) {
            val actualizado = puntosSantiago[idx].copy(
                completada = true,
                selfieTomada = puntosSantiago[idx].selfieTomada || esSelfie
            )
            puntosSantiago[idx] = actualizado
            if (puntoSeleccionado?.id == punto.id) puntoSeleccionado = actualizado
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val respPunto = RetrofitClient.backendApi.completarPunto(punto.id.toLong(), selfie = esSelfie)
                val respPuntaje = RetrofitClient.backendApi.actualizarPuntaje(
                    usuarioId.toLong(),
                    ActualizarPuntajeRequestDto(puntosGanados = puntosGanados, incrementoQr = !esSelfie)
                )

                withContext(Dispatchers.Main) {
                    if (respPunto.isSuccessful && respPunto.body()?.datos != null) {
                        val remoto = respPunto.body()!!.datos!!.aModelo()
                        val i = puntosSantiago.indexOfFirst { it.id == remoto.id }
                        if (i >= 0) puntosSantiago[i] = remoto
                        if (puntoSeleccionado?.id == remoto.id) puntoSeleccionado = remoto
                    }
                    if (respPuntaje.isSuccessful && respPuntaje.body()?.datos != null) {
                        val userRemoto = respPuntaje.body()!!.datos!!.aModelo()
                        usuarioActual = userRemoto
                        val uIdx = usuarios.indexOfFirst { it.id == userRemoto.id }
                        if (uIdx >= 0) usuarios[uIdx] = userRemoto
                        rankingUsuarios.clear()
                        rankingUsuarios.addAll(usuarios.sortedByDescending { it.puntaje })
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { marcarDesconexionBackend(e.localizedMessage) }
            }
        }
    }

    fun marcarVideoVisto(puntoId: Int): Boolean {
        val uId = usuarioActual?.id ?: return false
        val exito = dbHelper.marcarVideoVisto(uId, puntoId)
        val idx = puntosSantiago.indexOfFirst { it.id == puntoId }
        if (idx >= 0) {
            val actualizado = puntosSantiago[idx].copy(videoVisto = true)
            puntosSantiago[idx] = actualizado
            if (puntoSeleccionado?.id == puntoId) puntoSeleccionado = actualizado
        }
        recargarHistorial()
        return exito
    }

    fun limpiarEstadoQR() {
        videoQREscaneado = null
        mensajeErrorQR = null
        mensajeExitoQR = null
    }

    // =========================================================================
    // CRUD DE PUNTOS EN TERRENO (POST, PUT, DELETE)
    // =========================================================================
    fun guardarPuntoTerrenoBackend(
        nuevoPunto: PuntoInteres,
        onResultado: (Boolean, String?) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.crearPunto(nuevoPunto.aDto(incluirId = false))
                if (resp.isSuccessful && resp.body()?.exito == true && resp.body()?.datos != null) {
                    val guardado = resp.body()!!.datos!!.aModelo()
                    dbHelper.insertarPunto(guardado)
                    withContext(Dispatchers.Main) {
                        puntosSantiago.add(guardado)
                        puntoSeleccionado = guardado
                        onResultado(true, null)
                    }
                } else {
                    val msg = extraerMensajeErrorHttp(resp.errorBody()?.string(), "No se pudo guardar el punto")
                    withContext(Dispatchers.Main) { onResultado(false, msg) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
    }

    fun actualizarPuntoBackend(
        punto: PuntoInteres,
        onResultado: (Boolean, String?) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.actualizarPunto(
                    punto.id.toLong(),
                    punto.aDto(incluirId = true)
                )
                if (resp.isSuccessful && resp.body()?.exito == true && resp.body()?.datos != null) {
                    val actualizado = resp.body()!!.datos!!.aModelo()
                    dbHelper.insertarPunto(actualizado)
                    withContext(Dispatchers.Main) {
                        val idx = puntosSantiago.indexOfFirst { it.id == actualizado.id }
                        if (idx >= 0) puntosSantiago[idx] = actualizado
                        if (puntoSeleccionado?.id == actualizado.id) puntoSeleccionado = actualizado
                        onResultado(true, null)
                    }
                } else {
                    val msg = extraerMensajeErrorHttp(resp.errorBody()?.string(), "Error al actualizar punto")
                    withContext(Dispatchers.Main) { onResultado(false, msg) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
    }

    fun eliminarPuntoBackend(
        puntoId: Int,
        onResultado: (Boolean, String?) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val resp = RetrofitClient.backendApi.eliminarPunto(puntoId.toLong())
                if (resp.isSuccessful) {
                    withContext(Dispatchers.Main) {
                        puntosSantiago.removeAll { it.id == puntoId }
                        if (puntoSeleccionado?.id == puntoId) {
                            puntoSeleccionado = puntosSantiago.firstOrNull()
                        }
                        onResultado(true, null)
                    }
                } else {
                    val msg = extraerMensajeErrorHttp(resp.errorBody()?.string(), "Error al eliminar punto")
                    withContext(Dispatchers.Main) { onResultado(false, msg) }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    marcarDesconexionBackend(e.localizedMessage)
                    onResultado(false, "Sin conexión con el servidor")
                }
            }
        }
    }

    // =========================================================================
    // API EXTERNA PÚBLICA (OPEN-METEO CLIMA SANTIAGO)
    // =========================================================================
    fun consultarClimaExterno() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val respuesta = RetrofitClient.climaApi.obtenerClimaSantiago()
                if (respuesta.isSuccessful) {
                    val temp = respuesta.body()?.currentWeather?.temperature
                    val viento = respuesta.body()?.currentWeather?.windspeed
                    if (temp != null) {
                        withContext(Dispatchers.Main) {
                            climaActual = "Santiago: ${temp}°C • Viento: ${viento ?: 0.0} km/h"
                        }
                        return@launch
                    }
                }
                withContext(Dispatchers.Main) { climaActual = "Clima de Santiago no disponible" }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { climaActual = "Clima de Santiago no disponible" }
            }
        }
    }

    fun cambiarUrlServidorYReintentar(nuevaUrl: String) {
        RetrofitClient.actualizarUrlBase(nuevaUrl)
        urlServidorActual = RetrofitClient.urlBaseActual
        verificarYSincronizarBackend()
    }

    fun sincronizarDatos() {
        verificarYSincronizarBackend()
    }

    fun finalizarSincronizacion() {
        sincronizando = false
    }

    // =========================================================================
    // HELPERS PRIVADOS DE MAPEO Y PARSEO
    // =========================================================================
    private fun PuntoInteres.aDto(incluirId: Boolean): PuntoInteresDto = PuntoInteresDto(
        id = if (incluirId) id.toLong() else null,
        nombre = nombre.trim(),
        descripcion = descripcion.trim(),
        comuna = comuna.trim(),
        latitud = latitud,
        longitud = longitud,
        categoriaIA = categoriaIA.trim(),
        puntosRecompensa = puntosRecompensa,
        completada = completada,
        codigoQR = codigoQR,
        selfieTomada = selfieTomada,
        selfieUri = selfieUri,
        urlVideo = urlVideo,
        videoTitulo = videoTitulo,
        videoTema = videoTema,
        distanciaAprox = distanciaAprox,
        esHitoTuristico = esHitoTuristico,
        videoVisto = videoVisto
    )

    private fun PuntoInteresDto.aModelo(): PuntoInteres = PuntoInteres(
        id = id?.toInt() ?: 0,
        nombre = nombre,
        descripcion = descripcion ?: "",
        comuna = comuna ?: "Santiago Centro",
        latitud = latitud,
        longitud = longitud,
        categoriaIA = categoriaIA ?: "General",
        puntosRecompensa = puntosRecompensa ?: 10,
        completada = completada ?: false,
        codigoQR = codigoQR ?: "QR-SANTIAGO-${id ?: 0}",
        selfieTomada = selfieTomada ?: false,
        selfieUri = selfieUri,
        urlVideo = urlVideo ?: "https://www.youtube.com/watch?v=aircAruvnKk",
        videoTitulo = videoTitulo ?: nombre,
        videoTema = videoTema ?: (categoriaIA ?: "IA"),
        distanciaAprox = distanciaAprox ?: "250 m",
        esHitoTuristico = esHitoTuristico ?: true,
        videoVisto = videoVisto ?: false
    )

    private fun UsuarioDto.aModelo(): Usuario = Usuario(
        id = id?.toInt() ?: 0,
        email = email,
        nombre = nombre,
        alias = alias ?: nombre.substringBefore(" "),
        password = password ?: "",
        telefono = telefono ?: "+56 9 1234 5678",
        direccion = direccion ?: "Santiago Centro",
        avatar = avatar ?: "avatar_1",
        rol = rol ?: "Cliente",
        puntaje = puntaje ?: 0,
        qrEncontrados = qrEncontrados ?: 0
    )

    private fun extraerMensajeErrorHttp(errorJson: String?, defecto: String): String {
        if (errorJson.isNullOrBlank()) return defecto
        return try {
            JSONObject(errorJson).optString("mensaje").ifBlank { defecto }
        } catch (_: Exception) {
            defecto
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AprendoIARepository? = null

        fun getInstance(context: Context): AprendoIARepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AprendoIARepository(context).also { INSTANCE = it }
            }
        }
    }
}
