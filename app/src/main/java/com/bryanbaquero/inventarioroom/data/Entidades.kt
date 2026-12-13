package com.bryanbaquero.inventarioroom.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "categorias", indices = [Index(value = ["nombre"], unique = true)])
data class CategoriaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val descripcion: String? = null
)

@Entity(tableName = "donantes")
data class DonanteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val tipo: String,
    val telefono: String? = null
)

@Entity(
    tableName = "bienes",
    foreignKeys = [
        ForeignKey(
            entity = CategoriaEntity::class, parentColumns = ["id"],
            childColumns = ["categoria_id"], onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = DonanteEntity::class, parentColumns = ["id"],
            childColumns = ["donante_id"], onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoria_id"), Index("donante_id"), Index(value = ["codigo_barras"], unique = true)]
)
data class BienEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val cantidad: Int,
    @ColumnInfo(name = "stock_minimo") val stockMinimo: Int = 10,
    @ColumnInfo(name = "codigo_barras") val codigoBarras: String? = null,
    @ColumnInfo(name = "categoria_id") val categoriaId: Long,
    @ColumnInfo(name = "donante_id") val donanteId: Long? = null,
    @ColumnInfo(name = "fecha_registro") val fechaRegistro: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "movimientos",
    foreignKeys = [
        ForeignKey(
            entity = BienEntity::class, parentColumns = ["id"],
            childColumns = ["bien_id"], onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bien_id")]
)
data class MovimientoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "bien_id") val bienId: Long,
    val tipo: String,
    val cantidad: Int,
    val fecha: Long = System.currentTimeMillis(),
    val observacion: String? = null
)

data class BienConDetalle(
    @Embedded val bien: BienEntity,
    @Relation(parentColumn = "categoria_id", entityColumn = "id") val categoria: CategoriaEntity,
    @Relation(parentColumn = "donante_id", entityColumn = "id") val donante: DonanteEntity?
)

data class TotalPorCategoria(val categoria: String, val total: Int)
