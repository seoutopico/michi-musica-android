package com.ainalluna.michimusica.tags

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cómo se presenta la IA dentro de la hoja. Sin clave, la hoja es un editor manual sin rastro de IA. */
data class TagAiPanel(
    val available: Boolean = false,
    val running: Boolean = false,
    val error: String? = null,
    val onSuggest: (() -> Unit)? = null,
)

/**
 * Hoja de etiquetas de una canción o programa. La misma hoja sirve para etiquetar a mano y para revisar
 * una sugerencia de la IA: lo sugerido lleva borde discontinuo hasta que se toca o se aceptan todas.
 * Guardar escribe solo lo sólido; una fila vacía es preferible a una etiqueta dudosa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagEditorSheet(
    title: String, subtitle: String, kind: TagKind,
    current: Set<String>, suggested: Set<String>,
    onSave: (Set<String>) -> Unit, onDismiss: () -> Unit,
    ai: TagAiPanel = TagAiPanel(),
) {
    val colors = MaterialTheme.colorScheme
    var selection by remember(current, suggested) { mutableStateOf(current) }
    var pending by remember(current, suggested) { mutableStateOf(suggested - current) }
    val dimensions = TagVocabulary.dimensions(kind)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(if (pending.isNotEmpty()) "Sugerencia de la IA" else "Etiquetas", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 26.sp)
            Text(title, Modifier.padding(top = 6.dp), fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, Modifier.padding(top = 2.dp), color = colors.onSurfaceVariant, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (ai.available || pending.isNotEmpty()) Surface(Modifier.fillMaxWidth().padding(top = 12.dp), color = colors.surfaceContainerHigh, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(when {
                            ai.running -> "Pensando etiquetas…"
                            pending.isNotEmpty() -> "Toca una etiqueta discontinua para aceptarla, o acepta todas."
                            else -> "La IA puede proponer etiquetas a partir del título y el artista."
                        }, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp, color = colors.onSurfaceVariant)
                        if (ai.running) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else if (pending.isNotEmpty()) TextButton({ selection = TagVocabulary.sanitize(selection + pending, kind); pending = emptySet() }) { Text("Aceptar todas") }
                        else if (ai.available && ai.onSuggest != null) TextButton(ai.onSuggest, enabled = !ai.running) { Text("Sugerir") }
                    }
                    if (ai.error != null) Text(ai.error, Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error, fontSize = 13.sp)
                }
            }
            dimensions.forEach { dimension ->
                Text(dimension.label.uppercase(), Modifier.padding(top = 18.dp, bottom = 2.dp), fontSize = 12.sp, letterSpacing = 1.sp, color = colors.onSurfaceVariant)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TagVocabulary.of(dimension).forEach { def ->
                        val isSelected = def.code in selection
                        val isPending = def.code in pending
                        TagChip(def.label, isSelected, suggested = isPending, onClick = {
                            selection = TagVocabulary.toggle(selection, def.code)
                            pending = if (dimension.single) pending.filterNot { TagVocabulary.byCode(it)?.dimension == dimension }.toSet() else pending - def.code
                        })
                    }
                }
            }
            Text("Se guardan en Michi Etiquetas, dentro de tu carpeta. No cambian el archivo de audio.",
                Modifier.padding(top = 16.dp), color = colors.onSurfaceVariant, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onDismiss) { Text("Cancelar") }
                Button({ onSave(TagVocabulary.sanitize(selection, kind)) }, enabled = selection != current || pending.isEmpty() && suggested.isNotEmpty()) { Text("Guardar") }
            }
        }
    }
}
