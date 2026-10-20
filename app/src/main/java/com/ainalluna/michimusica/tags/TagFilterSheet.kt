package com.ainalluna.michimusica.tags

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Hoja «Filtrar por etiqueta»: todas las dimensiones con recuento en vivo. Lo que daría cero queda atenuado
 * pero visible, para que el vocabulario cerrado sea reconocible siempre. En modo lista pide además un nombre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagFilterSheet(
    kind: TagKind, initial: TagFilter,
    counts: (TagFilter) -> Map<String, Int>, matched: (TagFilter) -> Int, untagged: Int,
    nounSingular: String, nounPlural: String,
    onApply: (TagFilter) -> Unit, onDismiss: () -> Unit,
    saveAsList: Boolean = false, suggestedName: (TagFilter) -> String = { TagFilterRules.describe(it) },
    onSaveList: ((String, TagFilter) -> Unit)? = null,
    onTagUntagged: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    var filter by remember(initial) { mutableStateOf(initial) }
    var name by remember(initial) { mutableStateOf("") }
    val live = remember(filter) { counts(filter) }
    val total = remember(filter) { matched(filter) }
    val noun = if (total == 1) nounSingular else nounPlural
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(if (saveAsList) "Lista por etiqueta" else "Filtrar por etiqueta", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 26.sp)
            Text(when {
                filter.isEmpty -> "Elige etiquetas para acotar."
                total == 0 -> "Ninguna $nounSingular tiene estas etiquetas juntas. Quita una."
                else -> "$total $noun con la selección actual"
            }, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.onSurfaceVariant, fontSize = 14.sp)
            TagVocabulary.dimensions(kind).forEach { dimension ->
                Text(dimension.label.uppercase(), Modifier.padding(top = 18.dp, bottom = 2.dp), fontSize = 12.sp, letterSpacing = 1.sp, color = colors.onSurfaceVariant)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TagVocabulary.of(dimension).forEach { def ->
                        val selected = def.code in filter.codes
                        val count = live[def.code] ?: 0
                        TagChip(def.label, selected, count = if (selected) null else count, enabled = selected || count > 0 || filter.untagged,
                            onClick = { filter = TagFilter(TagVocabulary.toggle(filter.codes, def.code), untagged = false) })
                    }
                }
            }
            if (!saveAsList) {
                Text("PENDIENTE", Modifier.padding(top = 18.dp, bottom = 2.dp), fontSize = 12.sp, letterSpacing = 1.sp, color = colors.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagChip("Sin etiquetar", filter.untagged, count = if (filter.untagged) null else untagged, enabled = untagged > 0 || filter.untagged,
                        onClick = { filter = if (filter.untagged) TagFilter() else TagFilter(untagged = true) })
                    if (filter.untagged && onTagUntagged != null && untagged > 0) TextButton(onTagUntagged) { Text("Etiquetar con IA") }
                }
            }
            if (saveAsList) OutlinedTextField(name, { name = it.take(120) }, Modifier.fillMaxWidth().padding(top = 18.dp), singleLine = true,
                label = { Text("Nombre de la lista") }, placeholder = { Text(suggestedName(filter)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done))
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton({ filter = TagFilter() }, enabled = !filter.isEmpty) { Text("Limpiar") }
                if (saveAsList && onSaveList != null) Button({ onSaveList(name.ifBlank { suggestedName(filter) }, filter) }, enabled = !filter.isEmpty && !filter.untagged && total > 0) {
                    Text("Guardar lista")
                } else Button({ onApply(filter) }, enabled = filter.isEmpty || total > 0) {
                    Text(if (filter.isEmpty) "Ver todo" else "Ver $total $noun")
                }
            }
        }
    }
}
