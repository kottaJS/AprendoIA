package cl.duoc.aprendoia.model

/**
 * Jerarquía POO (Clase abstracta, herencia y polimorfismo) para gestionar
 * los 4 perfiles de usuario y sus privilegios diferenciados en la app.
 */
abstract class PerfilRol(
    val codigo: String,
    val etiqueta: String
) {
    abstract fun puedeCrearPuntos(): Boolean
    abstract fun puedeEditarYEliminarPuntos(): Boolean
    abstract fun puedeVerRankingGrupal(): Boolean
    abstract fun puedePublicarCapsulas(): Boolean

    open fun obtenerResumenPrivilegios(): String = "$etiqueta: Acceso estándar"

    companion object {
        fun desdeRol(rol: String?): PerfilRol = when (rol?.trim()?.lowercase()) {
            "admin" -> RolAdministrador()
            "gencont" -> RolGeneradorContenido()
            "supervisor", "guia" -> RolSupervisor()
            else -> RolEstudiante()
        }
    }
}

class RolAdministrador : PerfilRol("Admin", "Administrador") {
    override fun puedeCrearPuntos() = true
    override fun puedeEditarYEliminarPuntos() = true
    override fun puedeVerRankingGrupal() = true
    override fun puedePublicarCapsulas() = true
    override fun obtenerResumenPrivilegios() = "Control total de puntos, QR, usuarios y ranking"
}

class RolGeneradorContenido : PerfilRol("GenCont", "Generador de Contenido") {
    override fun puedeCrearPuntos() = true
    override fun puedeEditarYEliminarPuntos() = false
    override fun puedeVerRankingGrupal() = false
    override fun puedePublicarCapsulas() = true
    override fun obtenerResumenPrivilegios() = "Creación de nuevos hitos GPS y cápsulas de IA"
}

class RolSupervisor : PerfilRol("Supervisor", "Guía / Supervisor") {
    override fun puedeCrearPuntos() = false
    override fun puedeEditarYEliminarPuntos() = false
    override fun puedeVerRankingGrupal() = true
    override fun puedePublicarCapsulas() = false
    override fun obtenerResumenPrivilegios() = "Supervisión de avance y ranking grupal de estudiantes"
}

class RolEstudiante : PerfilRol("Cliente", "Estudiante") {
    override fun puedeCrearPuntos() = false
    override fun puedeEditarYEliminarPuntos() = false
    override fun puedeVerRankingGrupal() = false
    override fun puedePublicarCapsulas() = false
    override fun obtenerResumenPrivilegios() = "Exploración de Santiago, escaneo QR, selfies y trivias"
}
