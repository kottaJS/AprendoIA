package cl.duoc.aprendoia.network.dto

import com.google.gson.annotations.SerializedName

data class ApiResponseDto<T>(
    @SerializedName("exito") val exito: Boolean,
    @SerializedName("mensaje") val mensaje: String,
    @SerializedName("datos") val datos: T?,
    @SerializedName("timestamp") val timestamp: String?
)

data class PuntoInteresDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("comuna") val comuna: String? = "Santiago Centro",
    @SerializedName("latitud") val latitud: Double,
    @SerializedName("longitud") val longitud: Double,
    @SerializedName("categoriaIA") val categoriaIA: String? = "General",
    @SerializedName("puntosRecompensa") val puntosRecompensa: Int? = 10,
    @SerializedName("completada") val completada: Boolean? = false,
    @SerializedName("codigoQR") val codigoQR: String? = null,
    @SerializedName("selfieTomada") val selfieTomada: Boolean? = false,
    @SerializedName("selfieUri") val selfieUri: String? = null,
    @SerializedName("urlVideo") val urlVideo: String? = "https://www.youtube.com/watch?v=aircAruvnKk",
    @SerializedName("videoTitulo") val videoTitulo: String? = "",
    @SerializedName("videoTema") val videoTema: String? = "",
    @SerializedName("distanciaAprox") val distanciaAprox: String? = "250 m",
    @SerializedName("esHitoTuristico") val esHitoTuristico: Boolean? = true,
    @SerializedName("videoVisto") val videoVisto: Boolean? = false
)

data class UsuarioDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("email") val email: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("alias") val alias: String? = null,
    @SerializedName("password") val password: String? = null,
    @SerializedName("telefono") val telefono: String? = "+56 9 1234 5678",
    @SerializedName("direccion") val direccion: String? = "Santiago Centro",
    @SerializedName("avatar") val avatar: String? = "avatar_1",
    @SerializedName("rol") val rol: String? = "Cliente",
    @SerializedName("puntaje") val puntaje: Int? = 0,
    @SerializedName("qrEncontrados") val qrEncontrados: Int? = 0
)

data class LoginRequestDto(
    @SerializedName("emailOrAlias") val emailOrAlias: String,
    @SerializedName("password") val password: String
)

data class ActualizarPuntajeRequestDto(
    @SerializedName("puntosGanados") val puntosGanados: Int,
    @SerializedName("incrementoQr") val incrementoQr: Boolean = false
)

data class RecuperarPasswordRequestDto(
    @SerializedName("emailOrAlias") val emailOrAlias: String,
    @SerializedName("nuevaPassword") val nuevaPassword: String
)

data class ClimaResponseDto(
    @SerializedName("current_weather") val currentWeather: CurrentWeatherDto?
)

data class CurrentWeatherDto(
    @SerializedName("temperature") val temperature: Double,
    @SerializedName("windspeed") val windspeed: Double,
    @SerializedName("weathercode") val weathercode: Int,
    @SerializedName("time") val time: String
)
