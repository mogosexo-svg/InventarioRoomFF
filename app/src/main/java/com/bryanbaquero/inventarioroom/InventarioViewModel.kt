package com.bryanbaquero.inventarioroom

import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bryanbaquero.inventarioroom.data.BienEntity
import com.bryanbaquero.inventarioroom.data.CategoriaEntity
import com.bryanbaquero.inventarioroom.data.DonanteEntity
import com.bryanbaquero.inventarioroom.data.InventarioDatabase
import com.bryanbaquero.inventarioroom.data.InventarioRepository
import com.bryanbaquero.inventarioroom.data.Preferencias
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InventarioViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = InventarioRepository(InventarioDatabase.obtener(app))
    private val preferencias = Preferencias(app)
    private val mensajesCanal = Channel<String>(Channel.BUFFERED)
    val mensajes = mensajesCanal.receiveAsFlow()

    val bienes = repo.bienes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val totales = repo.totales.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val stockBajo = repo.stockBajo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val categorias = repo.categorias.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val donantes = repo.donantes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val usuario = preferencias.ultimoUsuario.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    init {
        viewModelScope.launch { repo.cargarDatosIniciales() }
    }

    fun movimientos(bienId: Long) = repo.movimientos(bienId)

    private fun ejecutar(exito: String, accion: suspend () -> Unit) = viewModelScope.launch {
        try {
            accion()
            mensajesCanal.send(exito)
        } catch (e: SQLiteConstraintException) {
            mensajesCanal.send(traducir(e.message.orEmpty()))
        } catch (e: IllegalArgumentException) {
            mensajesCanal.send(e.message.orEmpty())
        } catch (e: IllegalStateException) {
            mensajesCanal.send(e.message.orEmpty())
        }
    }

    fun registrar(nombre: String, cantidad: Int, codigo: String, categoriaId: Long, donante: String, onListo: () -> Unit) =
        ejecutar("Donación registrada") {
            repo.registrarDonacion(
                donante.trim().takeIf { it.isNotEmpty() }?.let { DonanteEntity(nombre = it, tipo = "PERSONA") },
                BienEntity(nombre = nombre.trim(), cantidad = cantidad, codigoBarras = codigo.trim().ifEmpty { null }, categoriaId = categoriaId)
            )
            onListo()
        }

    fun mover(bienId: Long, tipo: String, cantidad: Int) =
        ejecutar(if (tipo == "SALIDA") "Salida de $cantidad registrada" else "Entrada de $cantidad registrada") {
            repo.mover(bienId, tipo, cantidad)
        }

    fun editarBien(bien: BienEntity, onListo: () -> Unit) =
        ejecutar("Cambios guardados") { repo.actualizarBien(bien.copy(nombre = bien.nombre.trim())); onListo() }

    fun guardarCategoria(c: CategoriaEntity) =
        ejecutar(if (c.id == 0L) "Categoría creada" else "Categoría actualizada") { repo.guardarCategoria(c.copy(nombre = c.nombre.trim())) }

    fun guardarDonante(d: DonanteEntity) =
        ejecutar(if (d.id == 0L) "Donante creado" else "Donante actualizado") { repo.guardarDonante(d.copy(nombre = d.nombre.trim())) }

    fun guardarUsuario(nombre: String) = ejecutar("Usuario guardado con DataStore") {
        require(nombre.isNotBlank()) { "Escribe tu nombre" }
        preferencias.guardarUsuario(nombre)
    }

    fun eliminarBien(bien: BienEntity, onListo: () -> Unit) =
        ejecutar("Bien eliminado con su historial") { repo.eliminarBien(bien); onListo() }

    fun eliminarCategoria(c: CategoriaEntity) = ejecutar("Categoría eliminada") { repo.eliminarCategoria(c) }

    fun eliminarDonante(d: DonanteEntity) = ejecutar("Donante eliminado: sus bienes quedan como anónimos") { repo.eliminarDonante(d) }

    private fun traducir(error: String) = when {
        "categorias.nombre" in error -> "Esa categoría ya existe"
        "codigo_barras" in error -> "Ese código de barras ya está registrado"
        "FOREIGN KEY" in error -> "No se puede eliminar: la categoría todavía tiene bienes"
        "NOT NULL" in error -> "Falta un dato obligatorio"
        else -> "No se pudo guardar: $error"
    }
}
