package cl.duoc.aprendoia.network

import cl.duoc.aprendoia.network.dto.ActualizarPuntajeRequestDto
import cl.duoc.aprendoia.network.dto.ApiResponseDto
import cl.duoc.aprendoia.network.dto.ClimaResponseDto
import cl.duoc.aprendoia.network.dto.LoginRequestDto
import cl.duoc.aprendoia.network.dto.PuntoInteresDto
import cl.duoc.aprendoia.network.dto.RecuperarPasswordRequestDto
import cl.duoc.aprendoia.network.dto.UsuarioDto
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

/**
 * 1. Interface Retrofit para el Microservicio Propio (Spring Boot)
 */
interface AprendoIABackendApi {

    @GET("api/puntos")
    suspend fun obtenerPuntos(): Response<ApiResponseDto<List<PuntoInteresDto>>>

    @GET("api/puntos/{id}")
    suspend fun obtenerPuntoPorId(@Path("id") id: Long): Response<ApiResponseDto<PuntoInteresDto>>

    @GET("api/puntos/qr/{codigoQr}")
    suspend fun buscarPorQr(@Path("codigoQr") codigoQr: String): Response<ApiResponseDto<PuntoInteresDto>>

    @POST("api/puntos")
    suspend fun crearPunto(@Body nuevoPunto: PuntoInteresDto): Response<ApiResponseDto<PuntoInteresDto>>

    @PUT("api/puntos/{id}")
    suspend fun actualizarPunto(@Path("id") id: Long, @Body datos: PuntoInteresDto): Response<ApiResponseDto<PuntoInteresDto>>

    @DELETE("api/puntos/{id}")
    suspend fun eliminarPunto(@Path("id") id: Long): Response<ApiResponseDto<Void>>

    @PATCH("api/puntos/{id}/completar")
    suspend fun completarPunto(
        @Path("id") id: Long,
        @Query("selfie") selfie: Boolean = false
    ): Response<ApiResponseDto<PuntoInteresDto>>

    @GET("api/usuarios")
    suspend fun obtenerUsuarios(): Response<ApiResponseDto<List<UsuarioDto>>>

    @GET("api/usuarios/ranking")
    suspend fun obtenerRanking(): Response<ApiResponseDto<List<UsuarioDto>>>

    @POST("api/usuarios/login")
    suspend fun login(@Body request: LoginRequestDto): Response<ApiResponseDto<UsuarioDto>>

    @POST("api/usuarios")
    suspend fun registrarUsuario(@Body usuario: UsuarioDto): Response<ApiResponseDto<UsuarioDto>>

    @PUT("api/usuarios/{id}/perfil")
    suspend fun actualizarPerfil(
        @Path("id") id: Long,
        @Body datos: UsuarioDto
    ): Response<ApiResponseDto<UsuarioDto>>

    @PUT("api/usuarios/recuperar-password")
    suspend fun recuperarPassword(
        @Body request: RecuperarPasswordRequestDto
    ): Response<ApiResponseDto<UsuarioDto>>

    @PUT("api/usuarios/{id}/puntaje")
    suspend fun actualizarPuntaje(
        @Path("id") id: Long,
        @Body body: ActualizarPuntajeRequestDto
    ): Response<ApiResponseDto<UsuarioDto>>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): Response<ApiResponseDto<Void>>
}

/**
 * 2. Interface Retrofit para la API Externa Pública (Open-Meteo Clima Santiago)
 */
interface ClimaExternalApi {

    @GET("v1/forecast?latitude=-33.4489&longitude=-70.6693&current_weather=true")
    suspend fun obtenerClimaSantiago(): Response<ClimaResponseDto>
}

/**
 * 3. Cliente Singleton de Retrofit con autodetección y soporte de URL configurable
 */
object RetrofitClient {

    /**
     * Resuelve la URL base del backend según el entorno de ejecución:
     * Emulador Android usa 10.0.2.2; dispositivo físico vía adb reverse usa 127.0.0.1.
     */
    internal fun resolverUrlBackend(
        fingerprint: String?,
        model: String?,
        brand: String?,
        device: String?,
        product: String?,
        hardware: String? = null
    ): String {
        val fp = fingerprint ?: ""
        val mod = model ?: ""
        val br = brand ?: ""
        val dev = device ?: ""
        val prod = product ?: ""
        val hw = hardware ?: ""
        val esEmulador = fp.startsWith("generic") ||
                fp.startsWith("unknown") ||
                fp.contains("sdk_gphone") ||
                fp.contains("emulator", ignoreCase = true) ||
                fp.contains("vbox", ignoreCase = true) ||
                mod.contains("google_sdk") ||
                mod.contains("sdk_gphone") ||
                mod.contains("Emulator") ||
                mod.contains("Android SDK") ||
                dev.startsWith("emu") ||
                hw.contains("ranchu") ||
                hw.contains("goldfish") ||
                hw.contains("vbox86") ||
                (br.startsWith("generic") && dev.startsWith("generic")) ||
                "google_sdk" == prod ||
                prod.contains("sdk_gphone") ||
                prod.contains("emulator", ignoreCase = true)
        return if (esEmulador) "http://10.0.2.2:8080/" else "http://127.0.0.1:8080/"
    }

    private fun normalizarUrlBase(urlCruda: String): String {
        var limpia = urlCruda.trim()
        if (!limpia.startsWith("http://") && !limpia.startsWith("https://")) {
            limpia = "http://$limpia"
        }
        if (!limpia.endsWith("/")) {
            limpia = "$limpia/"
        }
        return limpia
    }

    private var urlPersonalizada: String? = null

    val urlBaseActual: String
        get() = urlPersonalizada ?: resolverUrlBackend(
            fingerprint = android.os.Build.FINGERPRINT,
            model = android.os.Build.MODEL,
            brand = android.os.Build.BRAND,
            device = android.os.Build.DEVICE,
            product = android.os.Build.PRODUCT,
            hardware = android.os.Build.HARDWARE
        )

    private const val EXTERNAL_API_BASE_URL = "https://api.open-meteo.com/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var backendApiCacheUrl: String? = null

    @Volatile
    private var backendApiInstancia: AprendoIABackendApi? = null

    val backendApi: AprendoIABackendApi
        get() {
            val destino = urlBaseActual
            val actual = backendApiInstancia
            if (actual != null && backendApiCacheUrl == destino) {
                return actual
            }
            return synchronized(this) {
                val recheck = backendApiInstancia
                if (recheck != null && backendApiCacheUrl == destino) {
                    recheck
                } else {
                    Retrofit.Builder()
                        .baseUrl(destino)
                        .client(okHttpClient)
                        .addConverterFactory(GsonConverterFactory.create())
                        .build()
                        .create(AprendoIABackendApi::class.java)
                        .also {
                            backendApiInstancia = it
                            backendApiCacheUrl = destino
                        }
                }
            }
        }

    fun actualizarUrlBase(nuevaUrl: String) {
        urlPersonalizada = if (nuevaUrl.isBlank()) null else normalizarUrlBase(nuevaUrl)
        backendApiInstancia = null
        backendApiCacheUrl = null
    }

    val climaApi: ClimaExternalApi by lazy {
        Retrofit.Builder()
            .baseUrl(EXTERNAL_API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaExternalApi::class.java)
    }
}
