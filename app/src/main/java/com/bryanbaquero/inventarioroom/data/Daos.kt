package com.bryanbaquero.inventarioroom.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BienDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(bien: BienEntity): Long

    @Update
    suspend fun actualizar(bien: BienEntity)

    @Delete
    suspend fun eliminar(bien: BienEntity)

    @Query("SELECT * FROM bienes WHERE id = :id")
    suspend fun porId(id: Long): BienEntity?

    @Query("SELECT * FROM bienes WHERE codigo_barras = :codigo LIMIT 1")
    suspend fun buscarPorCodigo(codigo: String): BienEntity?

    @Query("SELECT * FROM bienes WHERE cantidad < stock_minimo ORDER BY cantidad ASC")
    fun observarStockBajo(): Flow<List<BienEntity>>

    @Query("UPDATE bienes SET cantidad = cantidad + :delta WHERE id = :id")
    suspend fun ajustarCantidad(id: Long, delta: Int)
}

@Dao
interface CategoriaDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(c: CategoriaEntity): Long

    @Update
    suspend fun actualizar(c: CategoriaEntity)

    @Delete
    suspend fun eliminar(c: CategoriaEntity)

    @Query("SELECT * FROM categorias ORDER BY nombre")
    fun observarTodas(): Flow<List<CategoriaEntity>>

    @Query("SELECT COUNT(*) FROM categorias")
    suspend fun contar(): Int
}

@Dao
interface DonanteDao {
    @Insert
    suspend fun insertar(d: DonanteEntity): Long

    @Update
    suspend fun actualizar(d: DonanteEntity)

    @Delete
    suspend fun eliminar(d: DonanteEntity)

    @Query("SELECT * FROM donantes ORDER BY nombre")
    fun observarTodos(): Flow<List<DonanteEntity>>
}

@Dao
interface MovimientoDao {
    @Insert
    suspend fun insertar(m: MovimientoEntity): Long

    @Query("SELECT * FROM movimientos WHERE bien_id = :bienId ORDER BY fecha DESC, id DESC")
    fun observarDeBien(bienId: Long): Flow<List<MovimientoEntity>>

    @Query("SELECT COUNT(*) FROM movimientos WHERE bien_id = :bienId")
    suspend fun contarDeBien(bienId: Long): Int
}

@Dao
interface ReporteDao {
    @Transaction
    @Query("SELECT * FROM bienes ORDER BY nombre")
    fun observarConDetalle(): Flow<List<BienConDetalle>>

    @Query(
        """SELECT c.nombre AS categoria, COALESCE(SUM(b.cantidad), 0) AS total
           FROM categorias c LEFT JOIN bienes b ON b.categoria_id = c.id
           GROUP BY c.id ORDER BY total DESC"""
    )
    fun observarTotalesPorCategoria(): Flow<List<TotalPorCategoria>>
}
