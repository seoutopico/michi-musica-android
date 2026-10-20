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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ajustes › Etiquetas e IA. Sin clave, todo lo manual sigue operativo; la hoja explica qué se envía antes de pedir nada.
 * «Etiquetar lo nuevo» solo actúa al pulsar y se puede cancelar; lo ya guardado permanece como sugerencia.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsSettingsSheet(
    controller: TagsAiController,
    untaggedCount: Int, taggedCount: Int, pending: List<TagEntry>,
    onTagNew: () -> Unit, onReview: (TagEntry) -> Unit, onConfirmAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var key by remember { mutableStateOf("") }
    var modelField by remember(controller.model) { mutableStateOf(controller.model) }
    var advanced by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text("Etiquetas e IA", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 26.sp)
            Text("$taggedCount ${if (taggedCount == 1) "canción etiquetada" else "canciones etiquetadas"} · $untaggedCount sin etiquetar",
                Modifier.padding(top = 6.dp), color = colors.onSurfaceVariant, fontSize = 14.sp)

            SectionTitle("Clave de OpenAI")
            if (controller.hasKey) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Clave guardada · ${controller.maskedKey}", Modifier.weight(1f), fontSize = 15.sp)
                    TextButton({ controller.clearKey() }) { Text("Borrar clave", color = colors.error) }
                }
                Text("Se guarda cifrada en este dispositivo. Si la borras, el etiquetado a mano sigue funcionando.", color = colors.onSurfaceVariant, fontSize = 13.sp)
            } else {
                Text("Pega una clave de tu cuenta de OpenAI. Solo se usa cuando pulsas Sugerir, Etiquetar lo nuevo o Pedir a la IA.", color = colors.onSurfaceVariant, fontSize = 13.sp)
                OutlinedTextField(key, { key = it; controller.dismissErrors() }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true,
                    label = { Text("Clave (sk-…)") }, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    isError = controller.keyError != null)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button({ if (controller.saveKey(key)) key = "" }, Modifier.padding(top = 8.dp), enabled = key.isNotBlank()) { Text("Guardar clave") }
                }
            }
            controller.keyError?.let { Text(it, Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error, fontSize = 13.sp) }

            SectionTitle("Qué se envía")
            Text("El número, el título, el artista y el álbum de cada canción (o el título, autor y descripción de un programa), y el texto que escribas al pedir una lista. " +
                "Nunca el audio, los nombres de archivo de tu carpeta ni las letras. OpenAI también recibe tu dirección IP.", color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp)

            SectionTitle("Etiquetar lo nuevo")
            if (controller.running) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(controller.progress, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 14.sp)
                    TextButton({ controller.cancel() }) { Text("Cancelar") }
                }
            } else {
                Button(onTagNew, enabled = controller.hasKey && untaggedCount > 0) { Text("Etiquetar lo nuevo ($untaggedCount)") }
                Text(when {
                    !controller.hasKey -> "Necesita tu clave de OpenAI."
                    untaggedCount == 0 -> "Todo está etiquetado."
                    else -> "Se envían en lotes de ${TagSuggester.BATCH}. Las propuestas se guardan como sugerencias hasta que las confirmes."
                }, Modifier.padding(top = 4.dp), color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
            controller.lastBatchSummary?.let { Text(it, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 14.sp) }
            controller.batchError?.let { Text(it, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error, fontSize = 13.sp) }

            if (pending.isNotEmpty()) {
                SectionTitle("Sugerencias pendientes (${pending.size})")
                pending.take(12).forEach { entry ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.name.substringBeforeLast('.'), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(TagVocabulary.sorted(entry.codes).joinToString(" · ") { TagVocabulary.label(it) }, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton({ onReview(entry) }) { Text("Revisar") }
                    }
                }
                if (pending.size > 12) Text("y ${pending.size - 12} más", color = colors.onSurfaceVariant, fontSize = 13.sp)
                TextButton(onConfirmAll, Modifier.padding(top = 4.dp)) { Text("Confirmar todas") }
            }

            SectionTitle("Cómo se guardan")
            Text("En Michi Etiquetas/etiquetas.json dentro de tu carpeta de música, y una copia privada en este dispositivo. No se escriben en los archivos de audio.",
                color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp)

            TextButton({ advanced = !advanced }, Modifier.padding(top = 12.dp)) { Text(if (advanced) "Ocultar opciones avanzadas" else "Opciones avanzadas") }
            if (advanced) {
                Text("Modelo de OpenAI. Si el predeterminado deja de existir, escribe aquí otro con salidas estructuradas.", color = colors.onSurfaceVariant, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(modelField, { modelField = it }, Modifier.weight(1f), singleLine = true, label = { Text("Modelo") },
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done))
                    TextButton({ controller.saveModel(modelField) }, enabled = modelField.trim() != controller.model) { Text("Usar") }
                }
                if (controller.model != ApiKeyStore.DEFAULT_MODEL) TextButton({ controller.resetModel() }) { Text("Volver a ${ApiKeyStore.DEFAULT_MODEL}") }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) { TextButton(onDismiss) { Text("Listo") } }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.padding(top = 20.dp, bottom = 6.dp), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
}
