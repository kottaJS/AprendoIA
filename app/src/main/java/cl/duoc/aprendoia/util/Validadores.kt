package cl.duoc.aprendoia.util

/**
 * Validadores puros de reglas de negocio para formularios y datos de la app.
 */
object Validadores {

    fun validarLogin(emailOrAlias: String, password: String): String? {
        if (emailOrAlias.isBlank()) return "Ingresa tu correo o alias"
        if (password.length < 3) return "La contraseña debe tener al menos 3 caracteres"
        return null
    }

    fun validarRecuperarPassword(
        emailOrAlias: String,
        nuevaPassword: String,
        confirmarPassword: String
    ): String? {
        if (emailOrAlias.isBlank()) return "Ingresa el correo o alias de tu cuenta"
        if (nuevaPassword.trim().length < 3) return "La nueva contraseña debe tener al menos 3 caracteres"
        if (nuevaPassword != confirmarPassword) return "Las contraseñas no coinciden"
        return null
    }

    data class ResultadoValidacionRegistro(
        val errorNombre: String? = null,
        val errorEmail: String? = null,
        val errorPassword: String? = null
    ) {
        val esValido: Boolean
            get() = errorNombre == null && errorEmail == null && errorPassword == null
    }

    fun validarRegistro(nombre: String, email: String, password: String): ResultadoValidacionRegistro {
        val errNombre = if (nombre.trim().length < 3) "El nombre debe tener al menos 3 caracteres" else null
        val errEmail = if (email.isBlank() || !email.contains("@") || !email.contains(".")) {
            "Ingresa un correo institucional o personal válido"
        } else null
        val errPass = if (password.trim().length < 3) "La contraseña debe tener al menos 3 caracteres" else null
        return ResultadoValidacionRegistro(errNombre, errEmail, errPass)
    }

    data class ResultadoValidacionPunto(
        val errorNombre: String? = null,
        val errorDescripcion: String? = null,
        val errorCoordenadas: String? = null
    ) {
        val esValido: Boolean
            get() = errorNombre == null && errorDescripcion == null && errorCoordenadas == null
    }

    fun validarPuntoTerreno(
        nombre: String,
        descripcion: String,
        latText: String,
        lonText: String
    ): ResultadoValidacionPunto {
        val errNombre = if (nombre.isBlank()) "El nombre es obligatorio" else null
        val errDesc = if (descripcion.isBlank()) "La descripción es obligatoria" else null
        val lat = latText.toDoubleOrNull()
        val lon = lonText.toDoubleOrNull()
        val errCoord = when {
            lat == null || lon == null -> "Coordenadas inválidas"
            lat !in -90.0..90.0 || lon !in -180.0..180.0 -> "Coordenadas fuera de rango geográfico"
            else -> null
        }
        return ResultadoValidacionPunto(errNombre, errDesc, errCoord)
    }
}
