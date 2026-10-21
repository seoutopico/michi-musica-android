package com.ainalluna.michimusica.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import com.ainalluna.michimusica.library.Song
import com.ainalluna.michimusica.tags.*

/** Datos ficticios: títulos y etiquetas inventados para enseñar los estados; no describen la biblioteca real. */
private val tagSongs = listOf(
    Song("t1", "Nana del gato.mp3", "Nana del gato", "Michi", "Noches tranquilas", 228_000, "content://preview/t1".toUri()),
    Song("t2", "Noche sin prisa.mp3", "Noche sin prisa", "Michi", "Noches tranquilas", 261_000, "content://preview/t2".toUri()),
    Song("t3", "Fiesta en el puerto.mp3", "Fiesta en el puerto", "Brisa", "Verano", 192_000, "content://preview/t3".toUri()),
    Song("t4", "Camino al sur.mp3", "Camino al sur", "Brisa", "Verano", 220_000, "content://preview/t4".toUri()),
    Song("t5", "Lluvia en la ventana.mp3", "Lluvia en la ventana", "Michi", "Noches tranquilas", 302_000, "content://preview/t5".toUri()),
    Song("t6", "Sin etiquetar aún.mp3", "Sin etiquetar aún", "Alguien", "", 180_000, "content://preview/t6".toUri()),
)
private val tagCodes = mapOf(
    "t1" to setOf("E1", "A3", "M1", "G9"), "t2" to setOf("E1", "A2", "M1", "G7"), "t3" to setOf("E3", "A6", "M4", "G4"),
    "t4" to setOf("E2", "A1", "M5", "G1"), "t5" to setOf("E1", "A3", "M1", "M2", "G9"),
)
private fun tagsOf(song: Song): Set<String> = tagCodes[song.id].orEmpty()

@Composable
private fun TagsLibraryPreview(skin: MichiSkin, filter: TagFilter?, similar: Boolean = false) {
    val songs = when {
        similar -> tagSongs.filter { it.id in setOf("t2", "t5") }
        filter != null -> TagFilterRules.apply(filter, tagSongs, ::tagsOf)
        else -> tagSongs
    }
    MichiTheme(skin) {
        Scaffold(bottomBar = { Column { HomeMiniPlayer(tagSongs[0], false, 42_000, 228_000, true, true, 0, {}, {}, {}); HomeNavigation(0) {} } }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                LibraryHome(songs, "t1", false, true, false, null, if (filter != null) TagFilterRules.describe(filter) else null, 0,
                    {}, {}, {}, {}, {}, {}, onDelete = {}, onClassify = {},
                    tags = LibraryTags(
                        tagsOf = ::tagsOf,
                        topCodes = TagFilterRules.topCodes(tagSongs, ::tagsOf, TagKind.MUSIC),
                        counts = TagFilterRules.counts(tagSongs, ::tagsOf, filter ?: TagFilter(), TagKind.MUSIC),
                        activeFilter = filter,
                        headline = if (filter != null) TagFilterRules.headline(filter, songs.size, tagSongs.size) else if (similar) "Por ánimo y energía parecidos" else null,
                        similarBanner = if (similar) "Parecidas a Nana del gato · 2 canciones" else null,
                        showRowTags = similar,
                        onToggle = {}, onOpenFilter = {}, onSaveFilterAsList = if (filter != null) { {} } else null, onCloseSimilar = {},
                        onTags = {}, onSimilar = {}, onAddToList = {},
                    ))
            }
        }
    }
}

@Preview(name = "01 · Chips en reposo", group = "Etiquetas", widthDp = 412, heightDp = 900, showSystemUi = true)
@Composable private fun TagsChipsPreview() = TagsLibraryPreview(MichiSkin.MIDNIGHT, null)
@Preview(name = "02 · Filtro activo", group = "Etiquetas", widthDp = 412, heightDp = 900, showSystemUi = true)
@Composable private fun TagsFilterPreview() = TagsLibraryPreview(MichiSkin.MIDNIGHT, TagFilter(setOf("E1", "M1")))
@Preview(name = "03 · Parecidas", group = "Etiquetas", widthDp = 412, heightDp = 900, showSystemUi = true)
@Composable private fun TagsSimilarPreview() = TagsLibraryPreview(MichiSkin.MIDNIGHT, null, similar = true)
@Preview(name = "04 · Filtro Rosa texto grande", group = "Etiquetas", widthDp = 360, heightDp = 780, fontScale = 1.3f, showSystemUi = true)
@Composable private fun TagsFilterRosePreview() = TagsLibraryPreview(MichiSkin.ROSE, TagFilter(setOf("E1", "M1")))

@Preview(name = "05 · Hoja de filtro", group = "Etiquetas", widthDp = 412, heightDp = 900, showSystemUi = true)
@Composable private fun TagFilterSheetPreview() {
    MichiTheme(MichiSkin.MIDNIGHT) {
        TagFilterSheet(TagKind.MUSIC, TagFilter(setOf("E1", "M1")),
            counts = { TagFilterRules.counts(tagSongs, ::tagsOf, it, TagKind.MUSIC) },
            matched = { TagFilterRules.apply(it, tagSongs, ::tagsOf).size },
            untagged = TagFilterRules.untaggedCount(tagSongs, ::tagsOf), nounSingular = "canción", nounPlural = "canciones",
            onApply = {}, onDismiss = {})
    }
}

@Preview(name = "06 · Etiquetas a mano", group = "Etiquetas", widthDp = 412, heightDp = 900, showSystemUi = true)
@Composable private fun TagEditorManualPreview() {
    MichiTheme(MichiSkin.MIDNIGHT) {
        TagEditorSheet("Nana del gato", "Michi · Noches tranquilas", TagKind.MUSIC, current = setOf("E1", "A3", "M1", "G9"), suggested = emptySet(), onSave = {}, onDismiss = {})
    }
}

@Preview(name = "07 · Sugerencia de la IA (Rosa)", group = "Etiquetas", widthDp = 412, heightDp = 900, showSystemUi = true)
@Composable private fun TagEditorSuggestedPreview() {
    MichiTheme(MichiSkin.ROSE) {
        TagEditorSheet("Camino al sur", "Brisa · Verano", TagKind.MUSIC, current = emptySet(), suggested = setOf("E2", "A1", "M5", "G1"), onSave = {}, onDismiss = {},
            ai = TagAiPanel(available = true, onSuggest = {}))
    }
}

@Preview(name = "08 · Listas por etiqueta", group = "Etiquetas", widthDp = 412, heightDp = 900, showSystemUi = true)
@Composable private fun TagsListsPreview() {
    MichiTheme(MichiSkin.MIDNIGHT) {
        Scaffold(bottomBar = { HomeNavigation(2) {} }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                ListsHome(6, listOf(PlaylistCollection("own", "Mi lista propia", 4, editable = true), PlaylistCollection("imp", "Electrónica: de menos a más", 17, 2)), "d1", false, 0, {}, {}, {},
                    dynamicCollections = listOf(PlaylistCollection("d1", "Tranquila y Para dormir", 3, artworkSongs = tagSongs.take(3), dynamic = true), PlaylistCollection("d2", "Alegre o Festiva", 2, dynamic = true)),
                    addActions = ListAddActions({}, {}, null, "Añade tu clave de OpenAI en Ajustes › Etiquetas e IA", {}), onAction = { _, _ -> })
            }
        }
    }
}
