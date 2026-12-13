package com.bryanbaquero.inventarioroom

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bryanbaquero.inventarioroom.data.BienEntity
import com.bryanbaquero.inventarioroom.data.CategoriaEntity
import com.bryanbaquero.inventarioroom.data.DonanteEntity
import com.bryanbaquero.inventarioroom.data.InventarioDatabase
import com.bryanbaquero.inventarioroom.data.InventarioRepository
import com.bryanbaquero.inventarioroom.data.MovimientoEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventarioDaoTest {
    private lateinit var db: InventarioDatabase
    private lateinit var repo: InventarioRepository
    private var alimentos = 0L
    private var higiene = 0L

    @Before
    fun crear() = runTest {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), InventarioDatabase::class.java).build()
        repo = InventarioRepository(db)
        alimentos = db.categoriaDao().insertar(CategoriaEntity(nombre = "Alimentos"))
        higiene = db.categoriaDao().insertar(CategoriaEntity(nombre = "Higiene"))
    }

    @After
    fun cerrar() = db.close()

    private suspend fun bien(nombre: String, cant: Int, cat: Long = alimentos, codigo: String? = null, donante: Long? = null) =
        db.bienDao().insertar(BienEntity(nombre = nombre, cantidad = cant, categoriaId = cat, codigoBarras = codigo, donanteId = donante))

    private suspend fun esperaError(bloque: suspend () -> Unit) {
        try { bloque(); fail("Debía fallar") } catch (e: SQLiteConstraintException) { }
    }

    @Test
    fun insertarYLeerConRelaciones() = runTest {
        val d = db.donanteDao().insertar(DonanteEntity(nombre = "Supermaxi", tipo = "INSTITUCION"))
        bien("Arroz", 40, donante = d)
        val lista = db.reporteDao().observarConDetalle().first()
        assertEquals("Supermaxi", lista.single().donante?.nombre)
        assertEquals("Alimentos", lista.single().categoria.nombre)
    }

    @Test
    fun codigoRepetidoSeRechaza() = runTest {
        bien("Arroz", 40, codigo = "7861001")
        esperaError { bien("Otro", 1, codigo = "7861001") }
    }

    @Test
    fun categoriaInexistenteSeRechaza() = runTest {
        esperaError { bien("Huérfano", 1, cat = 999) }
    }

    @Test
    fun stockBajoYAjuste() = runTest {
        val id = bien("Atún", 6)
        bien("Arroz", 40)
        assertEquals(listOf("Atún"), db.bienDao().observarStockBajo().first().map { it.nombre })
        db.bienDao().ajustarCantidad(id, 10)
        assertTrue(db.bienDao().observarStockBajo().first().isEmpty())
    }

    @Test
    fun borrarCategoriaConBienesRestrict() = runTest {
        bien("Arroz", 40)
        esperaError { db.categoriaDao().eliminar(CategoriaEntity(id = alimentos, nombre = "Alimentos")) }
    }

    @Test
    fun borrarDonanteSetNull() = runTest {
        val d = db.donanteDao().insertar(DonanteEntity(nombre = "Ana", tipo = "PERSONA"))
        val id = bien("Chompa", 25, donante = d)
        db.donanteDao().eliminar(DonanteEntity(id = d, nombre = "Ana", tipo = "PERSONA"))
        assertNull(db.bienDao().porId(id)?.donanteId)
    }

    @Test
    fun borrarBienCascadeMovimientos() = runTest {
        val id = bien("Leche", 10)
        db.movimientoDao().insertar(MovimientoEntity(bienId = id, tipo = "ENTRADA", cantidad = 10))
        db.bienDao().eliminar(db.bienDao().porId(id)!!)
        assertEquals(0, db.movimientoDao().contarDeBien(id))
    }

    @Test
    fun totalesPorCategoriaJoin() = runTest {
        bien("Arroz", 40); bien("Atún", 16); bien("Jabón", 3, cat = higiene)
        val t = db.reporteDao().observarTotalesPorCategoria().first().associate { it.categoria to it.total }
        assertEquals(mapOf("Alimentos" to 56, "Higiene" to 3), t)
    }

    @Test
    fun donacionEnTransaccion() = runTest {
        val id = repo.registrarDonacion(DonanteEntity(nombre = "Fundación Sol", tipo = "INSTITUCION"),
            BienEntity(nombre = "Leche", cantidad = 30, categoriaId = alimentos, codigoBarras = "777"))
        assertEquals(1, db.movimientoDao().contarDeBien(id))
        val antes = db.donanteDao().observarTodos().first().size
        try {
            repo.registrarDonacion(DonanteEntity(nombre = "Otro", tipo = "PERSONA"),
                BienEntity(nombre = "Leche copia", cantidad = 5, categoriaId = alimentos, codigoBarras = "777"))
            fail("Debía fallar")
        } catch (e: SQLiteConstraintException) { }
        assertEquals("rollback: el donante del intento fallido no quedó guardado", antes, db.donanteDao().observarTodos().first().size)
    }

    @Test
    fun salidaSinStockNoSeRegistra() = runTest {
        val id = bien("Jabón", 3, cat = higiene)
        try { repo.mover(id, "SALIDA", 5); fail("Debía fallar") } catch (e: IllegalArgumentException) { }
        assertEquals(3, db.bienDao().porId(id)?.cantidad)
        assertEquals(0, db.movimientoDao().contarDeBien(id))
    }
}
