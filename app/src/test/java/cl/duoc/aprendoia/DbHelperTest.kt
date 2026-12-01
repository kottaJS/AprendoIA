package cl.duoc.aprendoia

import android.app.Application
import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import cl.duoc.aprendoia.data.AprendoIADbHelper
import cl.duoc.aprendoia.model.HistorialItem
import cl.duoc.aprendoia.model.PuntoInteres
import cl.duoc.aprendoia.model.Usuario
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.spyk
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de persistencia SQLite local (AprendoIADbHelper) con JUnit 4 + MockK.
 */
class DbHelperTest {

    private lateinit var app: Application
    private lateinit var db: SQLiteDatabase
    private lateinit var helper: AprendoIADbHelper

    @Before
    fun setUp() {
        app = mockk(relaxed = true)
        every { app.applicationContext } returns app
        db = mockk(relaxed = true)
        mockkConstructor(ContentValues::class)
        every { anyConstructed<ContentValues>().put(any<String>(), any<String>()) } returns Unit
        every { anyConstructed<ContentValues>().put(any<String>(), any<Int>()) } returns Unit
        every { anyConstructed<ContentValues>().put(any<String>(), any<Double>()) } returns Unit
        every { anyConstructed<ContentValues>().putNull(any()) } returns Unit

        helper = spyk(AprendoIADbHelper(app))
        every { helper.readableDatabase } returns db
        every { helper.writableDatabase } returns db
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    private fun crearCursorUsuario(): Cursor {
        val c = mockk<Cursor>(relaxed = true)
        every { c.moveToNext() } returnsMany listOf(true, false)
        every { c.moveToFirst() } returns true
        every { c.getInt(any()) } returns 1
        every { c.getString(any()) } returns "valor"
        return c
    }

    @Test
    fun testOnCreateYOnUpgradeTablasSQLite() {
        every { db.insert(any(), any(), any()) } returns 1L

        helper.onCreate(db)
        verify(atLeast = 5) { db.execSQL(match { it.contains("CREATE TABLE") }) }

        helper.onUpgrade(db, 1, 2)
        verify(atLeast = 5) { db.execSQL(match { it.contains("DROP TABLE") }) }
    }

    @Test
    fun testCrudUsuariosSQLiteLocal() {
        val userCursor = crearCursorUsuario()
        every { db.query(AprendoIADbHelper.TABLE_USUARIO, any(), any(), any(), any(), any(), any()) } returns userCursor
        every { db.insert(AprendoIADbHelper.TABLE_USUARIO, any(), any()) } returns 5L
        every { db.update(AprendoIADbHelper.TABLE_USUARIO, any(), any(), any()) } returns 1
        every { db.delete(any(), any(), any()) } returns 1

        val lista = helper.obtenerTodosLosUsuarios()
        assertEquals(1, lista.size)

        val c2 = crearCursorUsuario()
        every { db.query(AprendoIADbHelper.TABLE_USUARIO, any(), any(), any(), any(), any(), any()) } returns c2
        assertNotNull(helper.obtenerUsuarioPorId(1))

        val c3 = crearCursorUsuario()
        every { db.query(AprendoIADbHelper.TABLE_USUARIO, any(), any(), any(), any(), any(), any()) } returns c3
        assertNotNull(helper.obtenerUsuarioPorEmail("test@duocuc.cl"))

        val usuario = Usuario(id = 1, email = "test@duocuc.cl", nombre = "Maxi", rol = "Cliente")
        assertEquals(5L, helper.insertarUsuario(usuario))
        assertEquals(1, helper.actualizarUsuario(usuario))
        helper.guardarOActualizarUsuario(usuario)
        helper.guardarOActualizarUsuario(usuario.copy(id = 0))
        assertEquals(1, helper.eliminarUsuario(1))

        val c4 = crearCursorUsuario()
        every { db.query(AprendoIADbHelper.TABLE_USUARIO, any(), any(), any(), any(), any(), any()) } returns c4
        helper.obtenerUsuario()
    }

    @Test
    fun testPuntosDescubrimientosHistorialYNotificacionesSQLite() {
        val puntoCursor = mockk<Cursor>(relaxed = true)
        every { puntoCursor.moveToNext() } returnsMany listOf(true, false)
        every { puntoCursor.getInt(any()) } returns 1
        every { puntoCursor.getDouble(any()) } returns -33.44
        every { puntoCursor.getString(any()) } returns "texto"

        val descCursor = mockk<Cursor>(relaxed = true)
        every { descCursor.moveToFirst() } returnsMany listOf(true, false, true)
        every { descCursor.getInt(any()) } returns 0
        every { descCursor.getString(any()) } returns null

        every { db.query(AprendoIADbHelper.TABLE_PUNTOS, any(), any(), any(), any(), any(), any()) } returns puntoCursor
        every { db.query(AprendoIADbHelper.TABLE_DESCUBRIMIENTOS, any(), any(), any(), any(), any(), any()) } returns descCursor
        every { db.insertWithOnConflict(AprendoIADbHelper.TABLE_PUNTOS, any(), any(), any()) } returns 1L
        every { db.insert(any(), any(), any()) } returns 1L
        every { db.update(any(), any(), any(), any()) } returns 1

        val puntos = helper.obtenerTodosLosPuntos(usuarioId = 1)
        assertEquals(1, puntos.size)

        val puntoCursor2 = mockk<Cursor>(relaxed = true)
        every { puntoCursor2.moveToNext() } returnsMany listOf(true, false)
        every { puntoCursor2.getInt(any()) } returns 1
        every { puntoCursor2.getDouble(any()) } returns -33.44
        every { puntoCursor2.getString(any()) } returns "texto"
        every { db.query(AprendoIADbHelper.TABLE_PUNTOS, any(), any(), any(), any(), any(), any()) } returns puntoCursor2
        assertNotNull(helper.obtenerPuntoPorId(1))

        val punto = PuntoInteres(
            id = 1,
            nombre = "Moneda",
            descripcion = "Desc",
            comuna = "Santiago",
            latitud = -33.44,
            longitud = -70.65,
            categoriaIA = "IA",
            puntosRecompensa = 15,
            codigoQR = "QR-1"
        )
        assertTrue(helper.insertarPunto(punto))
        helper.actualizarPuntoCompletado(1, true, true)

        assertFalse(helper.esPuntoDescubiertoPorUsuario(1, 1))

        val noDesc = mockk<Cursor>(relaxed = true)
        every { noDesc.moveToFirst() } returns false
        every { db.query(AprendoIADbHelper.TABLE_DESCUBRIMIENTOS, any(), any(), any(), any(), any(), any()) } returns noDesc
        val uCur = crearCursorUsuario()
        every { db.query(AprendoIADbHelper.TABLE_USUARIO, any(), any(), any(), any(), any(), any()) } returns uCur
        val pCur = mockk<Cursor>(relaxed = true)
        every { pCur.moveToNext() } returnsMany listOf(true, false)
        every { pCur.getInt(any()) } returns 1
        every { pCur.getDouble(any()) } returns -33.44
        every { pCur.getString(any()) } returns "La Moneda"
        every { db.query(AprendoIADbHelper.TABLE_PUNTOS, any(), any(), any(), any(), any(), any()) } returns pCur
        assertTrue(helper.registrarDescubrimiento(1, 1, 15, false, null))

        val conDesc = mockk<Cursor>(relaxed = true)
        every { conDesc.moveToFirst() } returns true
        every { conDesc.getInt(any()) } returns 0
        every { db.query(AprendoIADbHelper.TABLE_DESCUBRIMIENTOS, any(), any(), any(), any(), any(), any()) } returns conDesc
        assertTrue(helper.registrarSelfiePunto(1, 1, "uri://foto"))
        assertTrue(helper.marcarVideoVisto(1, 1))

        val histCursor = mockk<Cursor>(relaxed = true)
        every { histCursor.moveToNext() } returnsMany listOf(true, false)
        every { histCursor.getInt(any()) } returns 1
        every { histCursor.getString(any()) } returns "QR"
        every { db.query(AprendoIADbHelper.TABLE_HISTORIAL, any(), any(), any(), any(), any(), any()) } returns histCursor
        assertEquals(1, helper.obtenerHistorialPorUsuario(1).size)
        assertEquals(1L, helper.insertarHistorial(HistorialItem(1, 1, "QR", "T", "L", "F", "H", 10)))

        val notifCursor = mockk<Cursor>(relaxed = true)
        every { notifCursor.moveToNext() } returnsMany listOf(true, false)
        every { notifCursor.isNull(any()) } returns false
        every { notifCursor.getInt(any()) } returns 1
        every { notifCursor.getString(any()) } returns "Aviso"
        every { db.query(AprendoIADbHelper.TABLE_NOTIFICACIONES, any(), any(), any(), any(), any(), any()) } returns notifCursor
        assertEquals(1, helper.obtenerTodasLasNotificaciones().size)
    }
}
