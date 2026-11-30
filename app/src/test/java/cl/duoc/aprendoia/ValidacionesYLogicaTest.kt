package cl.duoc.aprendoia

import cl.duoc.aprendoia.model.PerfilRol
import cl.duoc.aprendoia.model.RolAdministrador
import cl.duoc.aprendoia.model.RolEstudiante
import cl.duoc.aprendoia.model.RolGeneradorContenido
import cl.duoc.aprendoia.model.RolSupervisor
import cl.duoc.aprendoia.network.RetrofitClient
import cl.duoc.aprendoia.util.Validadores
import org.junit.Assert.*
import org.junit.Test

/**
 * Pruebas unitarias de reglas de negocio, validación de formularios y configuración de red.
 */
class ValidacionesYLogicaTest {

    @Test
    fun testValidarLoginCamposInvalidos() {
        assertNotNull(Validadores.validarLogin("", "123"))
        assertNotNull(Validadores.validarLogin("estudiante@duocuc.cl", "12"))
    }

    @Test
    fun testValidarLoginCredencialesFormatoCorrecto() {
        assertNull(Validadores.validarLogin("estudiante@duocuc.cl", "123"))
        assertNull(Validadores.validarLogin("Admin", "123"))
    }

    @Test
    fun testValidarRegistroDetectaDatosInvalidos() {
        val res = Validadores.validarRegistro("Jo", "correo_invalido", "1")
        assertFalse(res.esValido)
        assertNotNull(res.errorNombre)
        assertNotNull(res.errorEmail)
        assertNotNull(res.errorPassword)
    }

    @Test
    fun testValidarRegistroDatosCorrectos() {
        val res = Validadores.validarRegistro("Maximiliano Dinamarca", "maxi@duocuc.cl", "123456")
        assertTrue(res.esValido)
        assertNull(res.errorNombre)
        assertNull(res.errorEmail)
        assertNull(res.errorPassword)
    }

    @Test
    fun testValidarPuntoTerrenoRechazaCoordenadasInvalidas() {
        val res = Validadores.validarPuntoTerreno("", "", "abc", "-200.0")
        assertFalse(res.esValido)
        assertNotNull(res.errorNombre)
        assertNotNull(res.errorDescripcion)
        assertNotNull(res.errorCoordenadas)
    }

    @Test
    fun testValidarPuntoTerrenoAceptaDatosCorrectos() {
        val res = Validadores.validarPuntoTerreno(
            nombre = "Centro Cultural GAM",
            descripcion = "Espacio de arte y tecnología urbana.",
            latText = "-33.4396",
            lonText = "-70.6401"
        )
        assertTrue(res.esValido)
        assertNull(res.errorNombre)
        assertNull(res.errorDescripcion)
        assertNull(res.errorCoordenadas)
    }

    @Test
    fun testResolucionUrlEmuladorVsCelularFisico() {
        val urlEmulador = RetrofitClient.resolverUrlBackend(
            fingerprint = "google/sdk_gphone64_x86_64/emu64xa:15",
            model = "sdk_gphone64_x86_64",
            brand = "google",
            device = "emu64xa",
            product = "sdk_gphone64_x86_64"
        )
        val urlGenericEmulador = RetrofitClient.resolverUrlBackend(
            fingerprint = "generic/aosp/generic:14",
            model = "Emulator",
            brand = "generic",
            device = "generic",
            product = "google_sdk"
        )
        val urlHardwareRanchu = RetrofitClient.resolverUrlBackend(
            fingerprint = "google/aosp_x86/generic_x86:14",
            model = "Pixel 7",
            brand = "google",
            device = "panther",
            product = "sdk_gphone",
            hardware = "ranchu"
        )
        val urlFisico = RetrofitClient.resolverUrlBackend(
            fingerprint = "samsung/p3sxxx/p3s:14",
            model = "SM-G998B",
            brand = "samsung",
            device = "p3s",
            product = "p3sxxx",
            hardware = "exynos2100"
        )

        assertEquals("http://10.0.2.2:8080/", urlEmulador)
        assertEquals("http://10.0.2.2:8080/", urlGenericEmulador)
        assertEquals("http://10.0.2.2:8080/", urlHardwareRanchu)
        assertEquals("http://127.0.0.1:8080/", urlFisico)
    }

    @Test
    fun testCambiarUrlBasePersonalizada() {
        RetrofitClient.actualizarUrlBase("192.168.1.7:8080")
        assertEquals("http://192.168.1.7:8080/", RetrofitClient.urlBaseActual)
        RetrofitClient.actualizarUrlBase("")
    }

    @Test
    fun testValidarRecuperacionPassword() {
        assertNotNull(Validadores.validarRecuperarPassword("", "123", "123"))
        assertNotNull(Validadores.validarRecuperarPassword("estudiante@duocuc.cl", "12", "12"))
        assertNotNull(Validadores.validarRecuperarPassword("estudiante@duocuc.cl", "1234", "9999"))
        assertNull(Validadores.validarRecuperarPassword("estudiante@duocuc.cl", "nueva123", "nueva123"))
    }

    @Test
    fun testPolimorfismoYPrivilegiosDe4Roles() {
        val admin: PerfilRol = PerfilRol.desdeRol("Admin")
        val genCont: PerfilRol = PerfilRol.desdeRol("GenCont")
        val supervisor: PerfilRol = PerfilRol.desdeRol("Supervisor")
        val estudiante: PerfilRol = PerfilRol.desdeRol("Cliente")

        assertTrue(admin is RolAdministrador)
        assertTrue(genCont is RolGeneradorContenido)
        assertTrue(supervisor is RolSupervisor)
        assertTrue(estudiante is RolEstudiante)

        // Privilegios diferenciados por polimorfismo para los 4 roles
        assertTrue(admin.puedeCrearPuntos() && admin.puedeEditarYEliminarPuntos() && admin.puedeVerRankingGrupal() && admin.puedePublicarCapsulas())
        assertTrue(genCont.puedeCrearPuntos() && genCont.puedePublicarCapsulas() && !genCont.puedeEditarYEliminarPuntos() && !genCont.puedeVerRankingGrupal())
        assertTrue(supervisor.puedeVerRankingGrupal() && !supervisor.puedeCrearPuntos() && !supervisor.puedeEditarYEliminarPuntos() && !supervisor.puedePublicarCapsulas())
        assertFalse(estudiante.puedeCrearPuntos() || estudiante.puedeEditarYEliminarPuntos() || estudiante.puedeVerRankingGrupal() || estudiante.puedePublicarCapsulas())
    }
}
