package com.ainalluna.michimusica.youtube

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Cuántas búsquedas recientes conserva Buscar (B-037, D-018). */
internal const val RECENT_SEARCH_LIMIT = 8

/** La búsqueda nueva pasa al primer puesto, sin repetirse aunque cambien las mayúsculas, y la lista no pasa del límite. */
internal fun rememberedSearches(recents: List<String>, query: String, limit: Int = RECENT_SEARCH_LIMIT): List<String> {
    val clean = query.trim().replace(Regex("\\s+"), " ")
    if (clean.isEmpty()) return recents.take(limit)
    return (listOf(clean) + recents.filterNot { it.equals(clean, ignoreCase = true) }).take(limit)
}

/** Recientes que se enseñan mientras se escribe: todas con el campo vacío; si no, las que contienen el texto. */
internal fun matchingRecents(recents: List<String>, typed: String): List<String> {
    val wanted = typed.trim()
    return if (wanted.isEmpty()) recents else recents.filter { it.contains(wanted, ignoreCase = true) }
}

/** Guarda las búsquedas recientes en las preferencias privadas de la app. No salen del móvil. */
internal class RecentSearchStore(private val preferences: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("search_recents", Context.MODE_PRIVATE))
    fun load(): List<String> = preferences.getString(KEY, null).orEmpty().split('\n').filter { it.isNotBlank() }.take(RECENT_SEARCH_LIMIT)
    fun save(recents: List<String>) = preferences.edit { putString(KEY, recents.joinToString("\n")) }
    private companion object { const val KEY = "queries" }
}
