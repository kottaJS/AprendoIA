package cl.duoc.aprendoia

import android.app.Application
import cl.duoc.aprendoia.data.AprendoIADbHelper
import cl.duoc.aprendoia.data.AprendoIARepository
import cl.duoc.aprendoia.model.CapsulaIA
import cl.duoc.aprendoia.model.HistorialItem
import cl.duoc.aprendoia.model.NotificacionItem
import cl.duoc.aprendoia.model.PuntoInteres
import cl.duoc.aprendoia.model.RolAdministrador
import cl.duoc.aprendoia.model.RolEstudiante
import cl.duoc.aprendoia.model.RolGeneradorContenido
import cl.duoc.aprendoia.model.RolSupervisor
import cl.duoc.aprendoia.model.VideoIA
import cl.duoc.aprendoia.network.AprendoIABackendApi
import cl.duoc.aprendoia.network.ClimaExternalApi
import cl.duoc.aprendoia.network.RetrofitClient
import cl.duoc.aprendoia.network.dto.ApiResponseDto
import cl.duoc.aprendoia.network.dto.ClimaResponseDto
import cl.duoc.aprendoia.network.dto.CurrentWeatherDto
import cl.duoc.aprendoia.network.dto.PuntoInteresDto
import cl.duoc.aprendoia.network.dto.UsuarioDto
import cl.duoc.aprendoia.viewmodel.AnimacionesViewModel
import cl.duoc.aprendoia.viewmodel.AprendoIAViewModel
import cl.duoc.aprendoia.viewmodel.ColeccionViewModel
import cl.duoc.aprendoia.viewmodel.DetallePuntoViewModel
import cl.duoc.aprendoia.viewmodel.EscaneoQRViewModel
import cl.duoc.aprendoia.viewmodel.FormularioAdminViewModel
import cl.duoc.aprendoia.viewmodel.HistorialViewModel
import cl.duoc.aprendoia.viewmodel.HomeViewModel
import cl.duoc.aprendoia.viewmodel.LoginViewModel
import cl.duoc.aprendoia.viewmodel.MapaViewModel
import cl.duoc.aprendoia.viewmodel.MisionesViewModel
import cl.duoc.aprendoia.viewmodel.NotificacionesViewModel
import cl.duoc.aprendoia.viewmodel.PerfilViewModel
import cl.duoc.aprendoia.viewmodel.PuntajeProgresoViewModel
import cl.duoc.aprendoia.viewmodel.RegistroJugadorViewModel
import cl.duoc.aprendoia.viewmodel.ResultadoQRViewModel
import cl.duoc.aprendoia.viewmodel.SelfieTuristicaViewModel
import cl.duoc.aprendoia.viewmodel.VideoEducativoViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Pruebas unitarias de ViewModels y Repository (JUnit 4 + MockK).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelYRepositoryTest {

    private lateinit var app: Application
    private lateinit var mockBackend: AprendoIABackendApi
    private lateinit var mockClima: ClimaExternalApi

    private val puntoMonedaDto = PuntoInteresDto(
        id = 1L,
        nombre = "Palacio de La Moneda",
        descripcion = "Ética en IA",
        comuna = "Santiago Centro",
        latitud = -33.4429,
        longitud = -70.6539,
        categoriaIA = "Ética y Sociedad",
        puntosRecompensa = 15,
        codigoQR = "QR-MONEDA-IA-001",
        urlVideo = "https://www.youtube.com/watch?v=aircAruvnKk",
        videoTitulo = "Ética en IA",
        videoTema = "Gobernanza",
        esHitoTuristico = true
    )

    private val puntoPlazaDto = PuntoInteresDto(
        id = 2L,
        nombre = "Plaza de Armas",
        descripcion = "Visión Urbana",
        comuna = "Santiago Centro",
        latitud = -33.4372,
        longitud = -70.6506,
        categoriaIA = "Visión Artificial",
        puntosRecompensa = 20,
        codigoQR = "QR-PLAZA-IA-002",
        completada = true,
        videoVisto = true,
        esHitoTuristico = true
    )

    private val adminDto = UsuarioDto(
        id = 1L,
        email = "admin@duocuc.cl",
        nombre = "Administrador CITT",
        alias = "Admin",
        rol = "Admin",
        puntaje = 500,
        qrEncontrados = 4
    )

    private val genContDto = UsuarioDto(
        id = 2L,
        email = "gencont@duocuc.cl",
        nombre = "Generador de Contenido",
        alias = "GenCont",
        rol = "GenCont",
        puntaje = 300,
        qrEncontrados = 2
    )

    private val estudianteDto = UsuarioDto(
        id = 3L,
        email = "estudiante@duocuc.cl",
        nombre = "Maximiliano Dinamarca",
        alias = "Estudiante",
        rol = "Cliente",
        puntaje = 120,
        qrEncontrados = 3
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        resetRepositorySingleton()

        app = mockk(relaxed = true)
        every { app.applicationContext } returns app

        mockkConstructor(AprendoIADbHelper::class)
        every { anyConstructed<AprendoIADbHelper>().obtenerTodasLasNotificaciones() } returns emptyList()
        every { anyConstructed<AprendoIADbHelper>().obtenerHistorialPorUsuario(any()) } returns emptyList()
        every { anyConstructed<AprendoIADbHelper>().insertarPunto(any()) } returns true
        every { anyConstructed<AprendoIADbHelper>().guardarOActualizarUsuario(any()) } returns Unit
        every { anyConstructed<AprendoIADbHelper>().eliminarUsuario(any()) } returns 1
        every { anyConstructed<AprendoIADbHelper>().registrarDescubrimiento(any(), any(), any(), any(), any()) } returns true
        every { anyConstructed<AprendoIADbHelper>().marcarVideoVisto(any(), any()) } returns true

        mockBackend = mockk(relaxed = true)
        mockClima = mockk(relaxed = true)

        coEvery { mockBackend.obtenerPuntos() } returns okResp(listOf(puntoMonedaDto, puntoPlazaDto))
        coEvery { mockBackend.obtenerUsuarios() } returns okResp(listOf(adminDto, genContDto, estudianteDto))
        coEvery { mockClima.obtenerClimaSantiago() } returns Response.success(
            ClimaResponseDto(CurrentWeatherDto(22.5, 10.0, 0, "2026-12-01T15:00"))
        )

        mockkObject(RetrofitClient)
        every { RetrofitClient.backendApi } returns mockBackend
        every { RetrofitClient.climaApi } returns mockClima
    }

    private fun <T> okResp(datos: T, msg: String = "OK"): Response<ApiResponseDto<T>> =
        Response.success(ApiResponseDto(true, msg, datos, null))

    @After
    fun tearDown() {
        resetRepositorySingleton()
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun resetRepositorySingleton() {
        val field = AprendoIARepository::class.java.getDeclaredField("INSTANCE")
        field.isAccessible = true
        field.set(null, null)
    }

    private fun crearRepoSincronizado(): AprendoIARepository {
        val repo = AprendoIARepository.getInstance(app)
        var intentos = 0
        while (repo.verificandoBackend && intentos < 100) {
            Thread.sleep(25)
            intentos++
        }
        Thread.sleep(60)
        return repo
    }

    @Test
    fun testRepositorySincronizaBackendYClimaExterno() {
        val repo = crearRepoSincronizado()

        assertTrue(repo.backendConectado)
        assertFalse(repo.verificandoBackend)
        assertEquals(2, repo.puntosSantiago.size)
        assertEquals(3, repo.usuarios.size)
        assertTrue(repo.climaActual.contains("22.5"))
    }

    @Test
    fun testRepositoryBloqueaCuandoBackendNoResponde() {
        coEvery { mockBackend.obtenerPuntos() } throws IOException("Connection refused")

        val repo = AprendoIARepository.getInstance(app)
        val latch = CountDownLatch(1)
        var okRes = true
        repo.verificarYSincronizarBackend { ok, _ ->
            okRes = ok
            latch.countDown()
        }
        assertTrue(latch.await(3, TimeUnit.SECONDS))

        assertFalse(okRes)
        assertFalse(repo.backendConectado)
        assertNotNull(repo.errorConexionBackend)
    }

    @Test
    fun testLoginViewModelAutenticacionYRecuperacionPassword() {
        val repo = crearRepoSincronizado()
        coEvery { mockBackend.login(any()) } returns okResp(genContDto, "Login OK")
        coEvery { mockBackend.recuperarPassword(any()) } returns okResp(genContDto, "Clave actualizada")

        val vm = LoginViewModel(app)
        vm.onEmailChange("")
        vm.onPasswordChange("12")
        vm.autenticar {}
        assertNotNull(vm.errorMensaje)

        vm.onEmailChange("gencont@duocuc.cl")
        vm.onPasswordChange("123")
        vm.togglePasswordVisibility()
        assertTrue(vm.passwordVisible)

        val loginLatch = CountDownLatch(1)
        vm.autenticar { loginLatch.countDown() }
        assertTrue(loginLatch.await(3, TimeUnit.SECONDS))

        assertTrue(repo.estaAutenticado)
        assertTrue(repo.perfilRolActual is RolGeneradorContenido)

        vm.prepararRecuperacion()
        vm.recNuevaPassword = "abc"
        vm.recConfirmarPassword = "abc"
        vm.recuperarPassword()
        Thread.sleep(80)
        assertNotNull(vm.recExito)
    }

    @Test
    fun testRegistroJugadorViewModelValidacionYRegistroBackend() {
        val repo = crearRepoSincronizado()
        coEvery { mockBackend.registrarUsuario(any()) } returns okResp(
            estudianteDto.copy(id = 4L, email = "nuevo@duocuc.cl"),
            "Creado"
        )

        val vm = RegistroJugadorViewModel(app)
        vm.onNombreChange("No")
        vm.onEmailChange("malo")
        vm.onPasswordChange("1")
        vm.registrar {}
        assertNotNull(vm.errorNombre)
        assertNotNull(vm.errorEmail)
        assertNotNull(vm.errorPassword)

        vm.onNombreChange("Matías Carrasco")
        vm.onEmailChange("nuevo@duocuc.cl")
        vm.onPasswordChange("1234")
        vm.onTelefonoChange("+56911112222")
        vm.onDireccionChange("Providencia")
        vm.onAvatarChange("avatar_2")
        vm.togglePasswordVisibility()

        val regLatch = CountDownLatch(1)
        vm.registrar { regLatch.countDown() }
        assertTrue(regLatch.await(3, TimeUnit.SECONDS))

        assertTrue(repo.estaAutenticado)
        assertEquals("nuevo@duocuc.cl", repo.usuarioActual?.email)
    }

    @Test
    fun testHomeMapaColeccionYPuntajeViewModelsPorRol() {
        val repo = crearRepoSincronizado()
        repo.iniciarSesionDirecto(
            cl.duoc.aprendoia.model.Usuario(
                id = 1,
                email = "admin@duocuc.cl",
                nombre = "Administrador CITT",
                rol = "Admin",
                puntaje = 550,
                qrEncontrados = 4
            )
        )

        val homeVm = HomeViewModel(app)
        assertTrue(homeVm.perfilRol is RolAdministrador)
        assertEquals(2, homeVm.totalPuntos)
        assertEquals(1, homeVm.puntosDescubiertos)
        assertEquals(0.5f, homeVm.progresoPorcentaje, 0.01f)
        assertEquals("Palacio de La Moneda", homeVm.desafioPunto?.nombre)

        val mapaVm = MapaViewModel(app)
        mapaVm.onFiltroChange("Pendientes")
        assertEquals(1, mapaVm.puntosFiltrados.size)
        mapaVm.onFiltroChange("Todos")
        mapaVm.onBusquedaChange("Plaza")
        assertEquals(1, mapaVm.puntosFiltrados.size)

        val colVm = ColeccionViewModel(app)
        colVm.onFiltroChange("Videos")
        assertEquals(1, colVm.puntosFiltrados.size)
        assertEquals(1, colVm.totalTuristicos)

        val progVm = PuntajeProgresoViewModel(app)
        assertEquals("Explorador Experto IA", progVm.rangoTitulo)
        assertEquals(0.50f, progVm.porcentajeAvance, 0.01f)
    }

    @Test
    fun testFormularioAdminYMisionesViewModelCrudYCapsulaGenCont() {
        val repo = crearRepoSincronizado()
        repo.iniciarSesionDirecto(
            cl.duoc.aprendoia.model.Usuario(
                id = 2,
                email = "gencont@duocuc.cl",
                nombre = "Generador",
                rol = "GenCont",
                puntaje = 300
            )
        )

        coEvery { mockBackend.crearPunto(any()) } returns okResp(
            puntoMonedaDto.copy(id = 9L, nombre = "GAM"),
            "Creado"
        )
        coEvery { mockBackend.actualizarPunto(any(), any()) } returns okResp(
            puntoMonedaDto.copy(categoriaIA = "LLM", videoTitulo = "Cápsula LLM", urlVideo = "https://youtu.be/xyz"),
            "Actualizado"
        )
        coEvery { mockBackend.eliminarPunto(any()) } returns Response.success(
            ApiResponseDto(true, "Eliminado", null, null)
        )

        val formVm = FormularioAdminViewModel(app)
        formVm.actualizarCoordenadasGps(-33.4396, -70.6401)
        formVm.formNombre = "Centro Cultural GAM"
        formVm.formDescripcion = "Cultura e IA"
        formVm.formVideoTitulo = "Cápsula GAM"

        val createLatch = CountDownLatch(1)
        formVm.guardarPuntoTerreno { createLatch.countDown() }
        assertTrue(createLatch.await(3, TimeUnit.SECONDS))
        assertEquals(3, repo.puntosSantiago.size)

        val misionesVm = MisionesViewModel(app)
        assertTrue(misionesVm.perfilRol.puedePublicarCapsulas())
        assertFalse(misionesVm.perfilRol.puedeEditarYEliminarPuntos())

        val capLatch = CountDownLatch(1)
        var capOk = false
        misionesVm.actualizarCapsulaEducativa(
            punto = repo.puntosSantiago.first(),
            nuevaCategoriaIA = "LLM",
            nuevoVideoTitulo = "Cápsula LLM",
            nuevoVideoTema = "NLP",
            nuevaUrlVideo = "https://youtu.be/xyz"
        ) { ok, _ ->
            capOk = ok
            capLatch.countDown()
        }
        assertTrue(capLatch.await(3, TimeUnit.SECONDS))
        assertTrue(capOk)

        val delLatch = CountDownLatch(1)
        var delOk = false
        misionesVm.eliminarPunto(9) { ok, _ ->
            delOk = ok
            delLatch.countDown()
        }
        assertTrue(delLatch.await(3, TimeUnit.SECONDS))
        assertTrue(delOk)
    }

    @Test
    fun testPerfilViewModelYEscaneoQRYSelfieSincronizados() {
        val repo = crearRepoSincronizado()
        repo.iniciarSesionDirecto(
            cl.duoc.aprendoia.model.Usuario(
                id = 3,
                email = "estudiante@duocuc.cl",
                nombre = "Maxi",
                rol = "Cliente",
                puntaje = 120
            )
        )

        coEvery { mockBackend.actualizarPerfil(any(), any()) } returns okResp(
            estudianteDto.copy(nombre = "Maxi Actualizado")
        )
        coEvery { mockBackend.completarPunto(any(), any()) } returns okResp(
            puntoMonedaDto.copy(completada = true, selfieTomada = true),
            "Completado"
        )
        coEvery { mockBackend.actualizarPuntaje(any(), any()) } returns okResp(
            estudianteDto.copy(puntaje = 135, qrEncontrados = 4),
            "Sumado"
        )
        coEvery { mockBackend.eliminarUsuario(any()) } returns Response.success(
            ApiResponseDto(true, "Eliminado", null, null)
        )

        val qrVm = EscaneoQRViewModel(app)
        val detalleVm = DetallePuntoViewModel(app)
        val moneda = repo.puntosSantiago.first { it.id == 1 }
        detalleVm.seleccionarPunto(moneda)
        assertEquals("Palacio de La Moneda", detalleVm.puntoSeleccionado?.nombre)

        assertTrue(qrVm.procesarQR("QR-MONEDA-IA-001"))
        assertNotNull(qrVm.mensajeExito)
        assertTrue(repo.registrarSelfie(1, "content://foto.jpg"))
        assertTrue(repo.marcarVideoVisto(1))
        qrVm.limpiarEstado()
        assertNull(qrVm.mensajeExito)

        val perfilVm = PerfilViewModel(app)
        assertTrue(perfilVm.perfilRol is RolEstudiante)
        assertTrue(perfilVm.actualizarPerfil("Maxi Actualizado", "estudiante@duocuc.cl", "+569", "Santiago", "avatar_1"))
        Thread.sleep(60)
        assertEquals("Perfil actualizado", perfilVm.mensajeResultado)

        assertFalse(perfilVm.eliminarJugadorAdmin(99))
        repo.iniciarSesionDirecto(
            cl.duoc.aprendoia.model.Usuario(
                id = 1,
                email = "admin@duocuc.cl",
                nombre = "Admin",
                rol = "Admin"
            )
        )
        assertTrue(perfilVm.eliminarJugadorAdmin(99))
        perfilVm.cerrarSesion()
        assertFalse(repo.estaAutenticado)
    }

    @Test
    fun testSupervisorRolPermisosYHttpErrorLogin() {
        crearRepoSincronizado()
        coEvery { mockBackend.login(any()) } returns Response.error(
            401,
            "{\"exito\":false,\"mensaje\":\"Clave incorrecta\"}".toResponseBody("application/json".toMediaType())
        )

        val supRol = cl.duoc.aprendoia.model.PerfilRol.desdeRol("Supervisor")
        assertTrue(supRol is RolSupervisor)
        assertTrue(supRol.puedeVerRankingGrupal())
        assertFalse(supRol.puedePublicarCapsulas())

        val loginVm = LoginViewModel(app)
        loginVm.onEmailChange("supervisor@duocuc.cl")
        loginVm.onPasswordChange("mala")
        loginVm.autenticar { }
        Thread.sleep(100)
        assertNotNull(loginVm.errorMensaje)
        assertFalse(loginVm.cargando)
    }

    @Test
    fun testAprendoIAViewModelYViewModelsSecundariosCompletos() {
        val repo = crearRepoSincronizado()
        val sampleNotif = NotificacionItem(id = 1, titulo = "Nuevo Hito", mensaje = "Visita La Moneda", tiempo = "Ahora", puntoIdDestino = 1)
        val sampleHist = listOf(
            HistorialItem(id = 1, usuarioId = 1, tipo = "QR", titulo = "La Moneda", lugar = "Santiago", fecha = "Hoy", hora = "10:00", puntos = 15),
            HistorialItem(id = 2, usuarioId = 1, tipo = "Video", titulo = "Ética IA", lugar = "Santiago", fecha = "Hoy", hora = "10:05", puntos = 40),
            HistorialItem(id = 3, usuarioId = 1, tipo = "Selfie", titulo = "Selfie", lugar = "Santiago", fecha = "Hoy", hora = "10:10", puntos = 100)
        )
        every { anyConstructed<AprendoIADbHelper>().obtenerTodasLasNotificaciones() } returns listOf(sampleNotif)
        every { anyConstructed<AprendoIADbHelper>().obtenerHistorialPorUsuario(any()) } returns sampleHist

        val capsula = CapsulaIA(1, "Ética IA", "Ética", 5, 25, "Resumen breve")
        assertEquals("Ética IA", capsula.titulo)
        val vid = VideoIA("Título", "Desc", "https://youtu.be/1")
        assertEquals("Título", vid.titulo)

        val mainVm = AprendoIAViewModel(app)
        mainVm.iniciarSesionUsuario(
            cl.duoc.aprendoia.model.Usuario(id = 1, email = "admin@duocuc.cl", nombre = "Admin", rol = "Admin", puntaje = 500)
        )
        mainVm.recargarNotificaciones()
        mainVm.recargarHistorial()
        mainVm.recargarPuntos()
        mainVm.recargarUsuarios()
        assertEquals(1, mainVm.notificaciones.size)
        assertEquals(3, mainVm.historial.size)

        mainVm.sincronizarDatos()
        mainVm.finalizarSincronizacion()
        assertFalse(mainVm.sincronizando)
        mainVm.actualizarCoordenadasGps(-33.44, -70.65)
        assertTrue(mainVm.obtenerJsonEjemplo(repo.puntosSantiago.first()).contains("La Moneda"))

        coEvery { mockBackend.crearPunto(any()) } returns okResp(puntoMonedaDto.copy(id = 10L, nombre = "Nuevo"))
        mainVm.formNombre = "Test Punto"
        mainVm.formDescripcion = "Descripción válida"
        val crearLatch = CountDownLatch(1)
        mainVm.guardarPuntoTerreno { _, _ -> crearLatch.countDown() }
        assertTrue(crearLatch.await(3, TimeUnit.SECONDS))

        coEvery { mockBackend.actualizarPunto(any(), any()) } returns okResp(puntoMonedaDto.copy(nombre = "Editado"))
        val misionesVm = MisionesViewModel(app)
        misionesVm.onFiltroCategoriaChange("Visión Artificial")
        assertEquals(1, misionesVm.misionesFiltradas.size)
        misionesVm.onFiltroCategoriaChange("Todas")
        assertTrue(misionesVm.misionesFiltradas.isNotEmpty())
        val editLatch = CountDownLatch(1)
        misionesVm.actualizarPunto(repo.puntosSantiago.first(), "Editado", "Santiago", "IA", "Desc") { _, _ -> editLatch.countDown() }
        assertTrue(editLatch.await(3, TimeUnit.SECONDS))

        val homeVm = HomeViewModel(app)
        assertTrue(homeVm.videosVistos >= 1)
        assertNotNull(homeVm.estadoConexionBackend)
        homeVm.seleccionarPunto(repo.puntosSantiago.first())

        val animVm = AnimacionesViewModel()
        animVm.dispararTodas()
        animVm.toggleBucleContinuo()
        assertTrue(animVm.bucleContinuo)
        assertEquals(1, animVm.triggerLatido)

        val histVm = HistorialViewModel(app)
        histVm.onFiltroChange("QR")
        assertEquals(1, histVm.itemsFiltrados.size)
        histVm.onFiltroChange("Selfies")
        assertEquals(1, histVm.itemsFiltrados.size)
        histVm.onFiltroChange("Videos")
        assertEquals(1, histVm.itemsFiltrados.size)

        val notifVm = NotificacionesViewModel(app)
        notifVm.recargar()
        assertEquals(1, notifVm.cantidadNoLeidas)

        val resQrVm = ResultadoQRViewModel(app)
        assertNotNull(resQrVm.puntoSeleccionado)

        val selfieVm = SelfieTuristicaViewModel(app)
        selfieVm.onFotoCapturada(null)
        assertTrue(selfieVm.guardarSelfie())
        assertTrue(selfieVm.selfieGuardadaExitosamente)

        val videoVm = VideoEducativoViewModel(app)
        assertTrue(videoVm.marcarVideoVisto(1))
    }
}
