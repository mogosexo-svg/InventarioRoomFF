package com.bryanbaquero.inventarioroom.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

@Database(
    entities = [CategoriaEntity::class, DonanteEntity::class, BienEntity::class, MovimientoEntity::class],
    version = 1,
    exportSchema = true
)
abstract class InventarioDatabase : RoomDatabase() {
    abstract fun bienDao(): BienDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun donanteDao(): DonanteDao
    abstract fun movimientoDao(): MovimientoDao
    abstract fun reporteDao(): ReporteDao

    companion object {
        @Volatile private var instancia: InventarioDatabase? = null

        fun obtener(context: Context): InventarioDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, InventarioDatabase::class.java, "inventario.db")
                    .build().also { instancia = it }
            }
    }
}

class InventarioRepository(private val db: InventarioDatabase) {
    val bienes = db.reporteDao().observarConDetalle()
    val totales = db.reporteDao().observarTotalesPorCategoria()
    val stockBajo = db.bienDao().observarStockBajo()
    val categorias = db.categoriaDao().observarTodas()
    val donantes = db.donanteDao().observarTodos()

    fun movimientos(bienId: Long) = db.movimientoDao().observarDeBien(bienId)

    suspend fun registrarDonacion(donante: DonanteEntity?, bien: BienEntity): Long = db.withTransaction {
        validar(bien)
        require(bien.cantidad > 0) { "La donación debe tener al menos 1 unidad" }
        val donanteId = donante?.let { db.donanteDao().insertar(it) }
        val bienId = db.bienDao().insertar(bien.copy(donanteId = donanteId ?: bien.donanteId))
        db.movimientoDao().insertar(
            MovimientoEntity(
                bienId = bienId, tipo = "ENTRADA", cantidad = bien.cantidad,
                observacion = "Donación de ${donante?.nombre ?: "donante anónimo"}"
            )
        )
        bienId
    }

    suspend fun mover(bienId: Long, tipo: String, cantidad: Int) = db.withTransaction {
        val bien = db.bienDao().porId(bienId) ?: error("El bien ya no existe")
        val delta = if (tipo == "SALIDA") -cantidad else cantidad
        require(bien.cantidad + delta >= 0) { "No hay suficientes unidades" }
        require(bien.cantidad + delta <= MAXIMO) { "El stock no puede superar $MAXIMO unidades" }
        db.bienDao().ajustarCantidad(bienId, delta)
        db.movimientoDao().insertar(MovimientoEntity(bienId = bienId, tipo = tipo, cantidad = cantidad))
    }

    suspend fun actualizarBien(bien: BienEntity) = db.withTransaction {
        validar(bien)
        require(bien.stockMinimo in 0..MAXIMO) { "El stock mínimo debe estar entre 0 y $MAXIMO" }
        db.bienDao().actualizar(bien)
    }

    suspend fun guardarCategoria(c: CategoriaEntity) {
        require(c.nombre.isNotBlank()) { "La categoría necesita un nombre" }
        if (c.id == 0L) require(db.categoriaDao().insertar(c) != -1L) { "Esa categoría ya existe" }
        else db.categoriaDao().actualizar(c)
    }

    suspend fun guardarDonante(d: DonanteEntity) {
        require(d.nombre.isNotBlank()) { "El donante necesita un nombre" }
        if (d.id == 0L) db.donanteDao().insertar(d) else db.donanteDao().actualizar(d)
    }

    suspend fun eliminarBien(bien: BienEntity) = db.bienDao().eliminar(bien)
    suspend fun eliminarCategoria(c: CategoriaEntity) = db.categoriaDao().eliminar(c)
    suspend fun eliminarDonante(d: DonanteEntity) = db.donanteDao().eliminar(d)

    private fun validar(bien: BienEntity) {
        require(bien.nombre.isNotBlank()) { "El bien necesita un nombre" }
        require(bien.cantidad in 0..MAXIMO) { "La cantidad debe estar entre 0 y $MAXIMO" }
    }

    companion object {
        const val MAXIMO = 9999
    }

    suspend fun cargarDatosIniciales() = db.withTransaction {
        if (db.categoriaDao().contar() > 0) return@withTransaction
        val alimentos = db.categoriaDao().insertar(CategoriaEntity(nombre = "Alimentos"))
        val higiene = db.categoriaDao().insertar(CategoriaEntity(nombre = "Higiene"))
        val abrigo = db.categoriaDao().insertar(CategoriaEntity(nombre = "Abrigo"))
        val supermaxi = DonanteEntity(nombre = "Supermaxi", tipo = "INSTITUCION")
        registrarDonacion(supermaxi, BienEntity(nombre = "Arroz 1 kg", cantidad = 40, codigoBarras = "7861001", categoriaId = alimentos))
        registrarDonacion(DonanteEntity(nombre = "Ana Torres", tipo = "PERSONA"),
            BienEntity(nombre = "Atún", cantidad = 6, codigoBarras = "7861002", categoriaId = alimentos))
        registrarDonacion(null, BienEntity(nombre = "Jabón", cantidad = 3, codigoBarras = "7861003", categoriaId = higiene))
        registrarDonacion(null, BienEntity(nombre = "Chompa", cantidad = 25, codigoBarras = "7861004", categoriaId = abrigo))
    }
}
