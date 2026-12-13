package com.bryanbaquero.inventarioroom.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.preferencias by preferencesDataStore("preferencias")
private val ULTIMO_USUARIO = stringPreferencesKey("ultimo_usuario")

class Preferencias(private val context: Context) {
    val ultimoUsuario = context.preferencias.data.map { it[ULTIMO_USUARIO] ?: "" }

    suspend fun guardarUsuario(nombre: String) {
        context.preferencias.edit { it[ULTIMO_USUARIO] = nombre.trim() }
    }
}
