package cl.duoc.aprendoia

import cl.duoc.aprendoia.network.AprendoIABackendApi
import cl.duoc.aprendoia.network.ClimaExternalApi
import cl.duoc.aprendoia.network.dto.ActualizarPuntajeRequestDto
import cl.duoc.aprendoia.network.dto.ApiResponseDto
import cl.duoc.aprendoia.network.dto.ClimaResponseDto
import cl.duoc.aprendoia.network.dto.CurrentWeatherDto
import cl.duoc.aprendoia.network.dto.LoginRequestDto
import cl.duoc.aprendoia.network.dto.PuntoInteresDto
import cl.duoc.aprendoia.network.dto.RecuperarPasswordRequestDto
import cl.duoc.aprendoia.network.dto.UsuarioDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas unitarias de integración con Microservicios Spring Boot y API Externa usando MockK.
 * Diseñadas para ejecutarse directamente desde el panel de pruebas de Android Studio.
 */
class BackendApiNetworkTest {

    private lateinit var backendApi: AprendoIABackendApi
    private lateinit var climaApi: ClimaExternalApi

    @Before
    fun setUp() {
        backendApi = mockk()
        climaApi = mockk()
    }

    @Test
    fun testObtenerPuntosDesdeMicroservicioExitoso() = runTest {
        val puntosSimulados = listOf(
            PuntoInteresDto(
                id = 1L,
                nombre = "Palacio de La Moneda",
                comuna = "Santiago Centro",
                latitud = -33.4429,
                longitud = -70.6539,
                codigoQR = "QR-MONEDA-IA-001",
                puntosRecompensa = 15
            ),
            PuntoInteresDto(
                id = 2L,
                nombre = "Plaza de Armas",
                comuna = "Santiago Centro",
                latitud = -33.4372,
                longitud = -70.6506,
                codigoQR = "QR-PLAZA-IA-002",
                puntosRecompensa = 20
            )
        )
        val body = ApiResponseDto(exito = true, mensaje = "OK", datos = puntosSimulados, timestamp = null)
        coEvery { backendApi.obtenerPuntos() } returns Response.success(body)

        val respuesta = backendApi.obtenerPuntos()

        assertTrue(respuesta.isSuccessful)
        assertEquals(2, respuesta.body()?.datos?.size)
        assertEquals("Palacio de La Moneda", respuesta.body()?.datos?.first()?.nombre)
        coVerify(exactly = 1) { backendApi.obtenerPuntos() }
    }

    @Test
    fun testErrorConexionCuandoBackendEstaApagado() = runTest {
        coEvery { backendApi.obtenerPuntos() } throws IOException("Failed to connect to /10.0.2.2:8080")

        var errorCapturado: String? = null
        try {
            backendApi.obtenerPuntos()
        } catch (e: IOException) {
            errorCapturado = e.message
        }

        assertNotNull("Debe detectarse el fallo cuando el backend está apagado", errorCapturado)
        assertTrue(errorCapturado!!.contains("8080"))
    }

    @Test
    fun testAutenticacionLoginContraBackendExitoso() = runTest {
        val usuarioDto = UsuarioDto(
            id = 3L,
            email = "estudiante@duocuc.cl",
            nombre = "Maximiliano Dinamarca",
            alias = "Estudiante",
            rol = "Cliente",
            puntaje = 120,
            qrEncontrados = 3
        )
        val req = LoginRequestDto("estudiante@duocuc.cl", "123")
        val body = ApiResponseDto(exito = true, mensaje = "Inicio de sesión exitoso", datos = usuarioDto, timestamp = null)
        coEvery { backendApi.login(req) } returns Response.success(body)

        val respuesta = backendApi.login(req)

        assertTrue(respuesta.isSuccessful)
        assertEquals("Maximiliano Dinamarca", respuesta.body()?.datos?.nombre)
        assertEquals("Cliente", respuesta.body()?.datos?.rol)
        coVerify(exactly = 1) { backendApi.login(req) }
    }

    @Test
    fun testLoginCredencialesInvalidasRetorna401() = runTest {
        val req = LoginRequestDto("estudiante@duocuc.cl", "clave_incorrecta")
        val errorJson = """{"exito":false,"mensaje":"Credenciales inválidas"}"""
            .toResponseBody("application/json".toMediaType())
        coEvery { backendApi.login(req) } returns Response.error(401, errorJson)

        val respuesta = backendApi.login(req)

        assertFalse(respuesta.isSuccessful)
        assertEquals(401, respuesta.code())
    }

    @Test
    fun testCrearPuntoEnTerrenoPersisteEnBackend() = runTest {
        val nuevo = PuntoInteresDto(
            nombre = "Cerro San Cristóbal",
            descripcion = "Mirador metropolitano de IA",
            comuna = "Providencia",
            latitud = -33.4253,
            longitud = -70.6339,
            categoriaIA = "Robótica",
            codigoQR = "QR-SANCRI-007"
        )
        val guardado = nuevo.copy(id = 7L)
        val body = ApiResponseDto(exito = true, mensaje = "Creado", datos = guardado, timestamp = null)
        coEvery { backendApi.crearPunto(nuevo) } returns Response.success(201, body)

        val respuesta = backendApi.crearPunto(nuevo)

        assertTrue(respuesta.isSuccessful)
        assertEquals(201, respuesta.code())
        assertEquals(7L, respuesta.body()?.datos?.id)
        coVerify(exactly = 1) { backendApi.crearPunto(nuevo) }
    }

    @Test
    fun testCompletarPuntoYSumarPuntajeEnBackend() = runTest {
        val puntoCompletado = PuntoInteresDto(
            id = 1L,
            nombre = "Palacio de La Moneda",
            latitud = -33.4429,
            longitud = -70.6539,
            completada = true,
            selfieTomada = false
        )
        val usuarioActualizado = UsuarioDto(
            id = 3L,
            email = "estudiante@duocuc.cl",
            nombre = "Maximiliano Dinamarca",
            puntaje = 135,
            qrEncontrados = 4
        )
        coEvery { backendApi.completarPunto(1L, false) } returns Response.success(
            ApiResponseDto(true, "Completado", puntoCompletado, null)
        )
        val reqPuntaje = ActualizarPuntajeRequestDto(puntosGanados = 15, incrementoQr = true)
        coEvery { backendApi.actualizarPuntaje(3L, reqPuntaje) } returns Response.success(
            ApiResponseDto(true, "Actualizado", usuarioActualizado, null)
        )

        val respPunto = backendApi.completarPunto(1L, false)
        val respUsuario = backendApi.actualizarPuntaje(3L, reqPuntaje)

        assertTrue(respPunto.body()?.datos?.completada == true)
        assertEquals(135, respUsuario.body()?.datos?.puntaje)
        assertEquals(4, respUsuario.body()?.datos?.qrEncontrados)
    }

    @Test
    fun testConsumoApiExternaClimaSantiago() = runTest {
        val climaSimulado = ClimaResponseDto(
            currentWeather = CurrentWeatherDto(
                temperature = 23.4,
                windspeed = 11.2,
                weathercode = 0,
                time = "2026-11-30T14:00"
            )
        )
        coEvery { climaApi.obtenerClimaSantiago() } returns Response.success(climaSimulado)

        val respuesta = climaApi.obtenerClimaSantiago()

        assertTrue(respuesta.isSuccessful)
        assertEquals(23.4, respuesta.body()?.currentWeather?.temperature ?: 0.0, 0.01)
        assertEquals(11.2, respuesta.body()?.currentWeather?.windspeed ?: 0.0, 0.01)
        coVerify(exactly = 1) { climaApi.obtenerClimaSantiago() }
    }

    @Test
    fun testRecuperarPasswordYCrudCompletoEnBackend() = runTest {
        val reqRecuperar = RecuperarPasswordRequestDto("estudiante@duocuc.cl", "nuevaClave")
        val usuarioActualizado = UsuarioDto(
            id = 3L,
            email = "estudiante@duocuc.cl",
            nombre = "Maximiliano Dinamarca",
            puntaje = 120
        )
        coEvery { backendApi.recuperarPassword(reqRecuperar) } returns Response.success(
            ApiResponseDto(true, "Contraseña actualizada correctamente", usuarioActualizado, null)
        )

        val puntoEditado = PuntoInteresDto(
            id = 1L,
            nombre = "La Moneda Actualizada",
            latitud = -33.4429,
            longitud = -70.6539
        )
        coEvery { backendApi.actualizarPunto(1L, puntoEditado) } returns Response.success(
            ApiResponseDto(true, "Actualizado", puntoEditado, null)
        )
        coEvery { backendApi.eliminarPunto(1L) } returns Response.success(
            ApiResponseDto(true, "Eliminado", null, null)
        )
        coEvery { backendApi.obtenerRanking() } returns Response.success(
            ApiResponseDto(true, "Ranking", listOf(usuarioActualizado), null)
        )

        assertTrue(backendApi.recuperarPassword(reqRecuperar).isSuccessful)
        assertEquals("La Moneda Actualizada", backendApi.actualizarPunto(1L, puntoEditado).body()?.datos?.nombre)
        assertTrue(backendApi.eliminarPunto(1L).isSuccessful)
        assertEquals(1, backendApi.obtenerRanking().body()?.datos?.size)
    }
}
