package com.bryanbaquero.inventarioroom

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bryanbaquero.inventarioroom.data.CategoriaEntity
import com.bryanbaquero.inventarioroom.data.DonanteEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Azul = Color(0xFF1B2A4A)
private val Naranja = Color(0xFFEA600A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Barra(titulo: String, onVolver: (() -> Unit)? = null, acciones: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(titulo, fontWeight = FontWeight.Bold) },
        navigationIcon = { if (onVolver != null) TextButton(onClick = onVolver) { Text("Volver", color = Color.White) } },
        actions = { acciones() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Azul, titleContentColor = Color.White)
    )
}

@Composable
fun Etiqueta(texto: String, color: Color) {
    Text(
        texto, color = Color.White, style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.background(color, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
fun PantallaInventario(vm: InventarioViewModel, avisos: SnackbarHostState, onNuevo: () -> Unit, onVer: (Long) -> Unit, onAdmin: () -> Unit) {
    val bienes by vm.bienes.collectAsState()
    val totales by vm.totales.collectAsState()
    val bajo by vm.stockBajo.collectAsState()
    val usuario by vm.usuario.collectAsState()
    val hoy = remember { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()) }
    Scaffold(
        topBar = { Barra("Inventario FF · Room", acciones = { TextButton(onClick = onAdmin) { Text("Catálogos", color = Color.White) } }) },
        snackbarHost = { SnackbarHost(avisos) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onNuevo, containerColor = Naranja, contentColor = Color.White) { Text("Registrar donación") }
        }
    ) { espacio ->
        LazyColumn(
            Modifier.fillMaxSize().padding(espacio),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().background(Azul, RoundedCornerShape(20.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Usuario: ${usuario.ifEmpty { "sin registrar" }} · $hoy", color = Color(0xFFFFB68F), fontWeight = FontWeight.Bold)
                    Text("Unidades por categoría (JOIN)", color = Color.White, fontWeight = FontWeight.Bold)
                    totales.forEach { Text("${it.categoria}: ${it.total} u.", color = Color.White) }
                    Text("Stock bajo: ${bajo.size} bienes", color = Color(0xFFFFB68F), fontWeight = FontWeight.Bold)
                }
            }
            item { Text("${bienes.size} bienes guardados en la base local", style = MaterialTheme.typography.labelLarge) }
            items(bienes, key = { it.bien.id }) { d ->
                ElevatedCard(onClick = { onVer(d.bien.id) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(d.bien.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("Donante: ${d.donante?.nombre ?: "Anónimo"}", style = MaterialTheme.typography.bodySmall)
                            Etiqueta(d.categoria.nombre, Azul)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${d.bien.cantidad}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                                color = if (d.bien.cantidad < d.bien.stockMinimo) Naranja else Azul)
                            Text(if (d.bien.cantidad < d.bien.stockMinimo) "stock bajo" else "unidades", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaDonacion(vm: InventarioViewModel, avisos: SnackbarHostState, onVolver: () -> Unit) {
    val categorias by vm.categorias.collectAsState()
    var nombre by rememberSaveable { mutableStateOf("") }
    var cantidad by rememberSaveable { mutableStateOf("") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var donante by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(0L) }
    val cant = cantidad.toIntOrNull()
    val valido = nombre.isNotBlank() && cant != null && cant > 0 && categoria != 0L
    Scaffold(topBar = { Barra("Registrar donación", onVolver) }, snackbarHost = { SnackbarHost(avisos) }) { espacio ->
        Column(
            Modifier.fillMaxSize().padding(espacio).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre del bien") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(cantidad, { cantidad = it.filter(Char::isDigit) }, label = { Text("Cantidad") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(codigo, { codigo = it.filter(Char::isDigit) }, label = { Text("Código de barras") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            Text("Categoría")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categorias.forEach { c -> FilterChip(selected = categoria == c.id, onClick = { categoria = c.id }, label = { Text(c.nombre) }) }
            }
            OutlinedTextField(donante, { donante = it }, label = { Text("Donante (vacío = anónimo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Se guardan juntos el donante, el bien y su movimiento de entrada en una sola transacción.",
                style = MaterialTheme.typography.bodySmall)
            Button(onClick = { vm.registrar(nombre, cant ?: 0, codigo, categoria, donante, onVolver) }, enabled = valido,
                modifier = Modifier.fillMaxWidth()) { Text("Guardar donación") }
        }
    }
}

@Composable
fun PantallaDetalle(vm: InventarioViewModel, avisos: SnackbarHostState, bienId: Long, onEditar: () -> Unit, onVolver: () -> Unit) {
    val bienes by vm.bienes.collectAsState()
    val movs by remember(bienId) { vm.movimientos(bienId) }.collectAsState(emptyList())
    val d = bienes.find { it.bien.id == bienId }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale.US) }
    Scaffold(topBar = { Barra("Detalle", onVolver) }, snackbarHost = { SnackbarHost(avisos) }) { espacio ->
        if (d == null) {
            Box(Modifier.fillMaxSize().padding(espacio), contentAlignment = Alignment.Center) { Text("El bien ya no existe") }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(espacio), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(d.bien.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${d.bien.cantidad} unidades · mínimo ${d.bien.stockMinimo}")
                Text("Categoría: ${d.categoria.nombre} · Donante: ${d.donante?.nombre ?: "Anónimo"}")
                Text("Código: ${d.bien.codigoBarras ?: "sin código"} · id ${d.bien.id}")
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.mover(bienId, "ENTRADA", 5) }) { Text("Entrada +5") }
                    OutlinedButton(onClick = { vm.mover(bienId, "SALIDA", 5) }) { Text("Salida -5") }
                    OutlinedButton(onClick = onEditar) { Text("Editar") }
                }
            }
            item { Text("Historial de movimientos (${movs.size})", fontWeight = FontWeight.Bold) }
            items(movs, key = { it.id }) { m ->
                Row(Modifier.fillMaxWidth().background(Color(0xFFF4F6FA), RoundedCornerShape(12.dp)).padding(12.dp)) {
                    Etiqueta(m.tipo, if (m.tipo == "SALIDA") Naranja else Azul)
                    Text("  ${m.cantidad} u. · ${fmt.format(Date(m.fecha))}", Modifier.weight(1f))
                }
                m.observacion?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 12.dp)) }
            }
            item {
                OutlinedButton(onClick = { vm.eliminarBien(d.bien, onVolver) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Eliminar bien (borra su historial: CASCADE)", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun PantallaEditar(vm: InventarioViewModel, avisos: SnackbarHostState, bienId: Long, onVolver: () -> Unit) {
    val bienes by vm.bienes.collectAsState()
    val categorias by vm.categorias.collectAsState()
    val donantes by vm.donantes.collectAsState()
    val d = bienes.find { it.bien.id == bienId } ?: return
    var nombre by rememberSaveable { mutableStateOf(d.bien.nombre) }
    var minimo by rememberSaveable { mutableStateOf(d.bien.stockMinimo.toString()) }
    var codigo by rememberSaveable { mutableStateOf(d.bien.codigoBarras.orEmpty()) }
    var categoria by rememberSaveable { mutableStateOf(d.bien.categoriaId) }
    var donante by rememberSaveable { mutableStateOf(d.bien.donanteId ?: 0L) }
    Scaffold(topBar = { Barra("Editar bien", onVolver) }, snackbarHost = { SnackbarHost(avisos) }) { espacio ->
        Column(
            Modifier.fillMaxSize().padding(espacio).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre del bien") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(minimo, { minimo = it.filter(Char::isDigit) }, label = { Text("Stock mínimo") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(codigo, { codigo = it.filter(Char::isDigit) }, label = { Text("Código de barras") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            Text("Categoría")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categorias.forEach { c -> FilterChip(selected = categoria == c.id, onClick = { categoria = c.id }, label = { Text(c.nombre) }) }
            }
            Text("Donante")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = donante == 0L, onClick = { donante = 0L }, label = { Text("Anónimo") })
                donantes.forEach { dn -> FilterChip(selected = donante == dn.id, onClick = { donante = dn.id }, label = { Text(dn.nombre) }) }
            }
            Text("La cantidad se cambia con entradas y salidas para no perder el historial.", style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    vm.editarBien(
                        d.bien.copy(nombre = nombre, stockMinimo = minimo.toIntOrNull() ?: -1, codigoBarras = codigo.ifEmpty { null },
                            categoriaId = categoria, donanteId = donante.takeIf { it != 0L }), onVolver
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar cambios") }
        }
    }
}

@Composable
fun Catalogo(titulo: String, nombres: List<Pair<Long, String>>, onGuardar: (Long, String) -> Unit, onEliminar: (Long) -> Unit) {
    var id by rememberSaveable { mutableStateOf(0L) }
    var texto by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(texto, { texto = it }, label = { Text(if (id == 0L) "Nuevo" else "Editando") }, singleLine = true, modifier = Modifier.weight(1f))
            TextButton(onClick = { onGuardar(id, texto); id = 0L; texto = "" }) { Text(if (id == 0L) "Agregar" else "Guardar") }
        }
        nombres.forEach { (clave, nombre) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { id = clave; texto = nombre }, modifier = Modifier.weight(1f)) { Text(nombre, Modifier.fillMaxWidth()) }
                TextButton(onClick = { onEliminar(clave) }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
fun PantallaCatalogos(vm: InventarioViewModel, avisos: SnackbarHostState, onVolver: () -> Unit) {
    val categorias by vm.categorias.collectAsState()
    val donantes by vm.donantes.collectAsState()
    val usuario by vm.usuario.collectAsState()
    var nombreUsuario by rememberSaveable(usuario) { mutableStateOf(usuario) }
    Scaffold(topBar = { Barra("Catálogos", onVolver) }, snackbarHost = { SnackbarHost(avisos) }) { espacio ->
        Column(Modifier.fillMaxSize().padding(espacio).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Usuario responsable (DataStore)", fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(nombreUsuario, { nombreUsuario = it }, singleLine = true, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.guardarUsuario(nombreUsuario) }) { Text("Guardar") }
            }
            Catalogo("Categorías · eliminar usa RESTRICT", categorias.map { it.id to it.nombre },
                { id, n -> vm.guardarCategoria(categorias.find { it.id == id }?.copy(nombre = n) ?: CategoriaEntity(nombre = n)) },
                { id -> categorias.find { it.id == id }?.let(vm::eliminarCategoria) })
            Catalogo("Donantes · eliminar usa SET_NULL", donantes.map { it.id to "${it.nombre}" },
                { id, n -> vm.guardarDonante(donantes.find { it.id == id }?.copy(nombre = n) ?: DonanteEntity(nombre = n, tipo = "PERSONA")) },
                { id -> donantes.find { it.id == id }?.let(vm::eliminarDonante) })
        }
    }
}
