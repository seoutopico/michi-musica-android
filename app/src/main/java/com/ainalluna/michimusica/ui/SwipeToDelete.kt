package com.ainalluna.michimusica.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ainalluna.michimusica.R
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** La fila se borra al soltarla cuando ha cruzado un tercio de su ancho hacia la izquierda (B-039, D-019). */
internal fun swipeDeletes(offset: Float, width: Int): Boolean = width > 0 && -offset >= width / 3f

/**
 * Deslizar una fila hacia la izquierda para borrarla (B-039, D-019). El gesto nunca es el único camino:
 * la misma acción está en el menú de la fila y, para lectores de pantalla, como acción con nombre.
 * No pregunta: quien recibe [onDelete] enseña la barra con «Deshacer».
 */
@Composable
internal fun SwipeToDelete(label: String, onDelete: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    if (!enabled) { Box(modifier) { content() }; return }
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val delete by rememberUpdatedState(onDelete)
    var offset by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(0) }
    val armed = swipeDeletes(offset, width)
    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    Box(modifier.onSizeChanged { width = it.width }
        .semantics { customActions = listOf(CustomAccessibilityAction(label) { delete(); true }) }) {
        if (offset != 0f) Row(Modifier.matchParentSize().padding(vertical = 2.dp).clip(RoundedCornerShape(12.dp)).background(colors.errorContainer).padding(end = 20.dp),
            horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text("Borrar", color = colors.onErrorContainer, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            HomeIcon(R.drawable.ic_home_delete, null, Modifier.padding(start = 10.dp).size(if (armed) 30.dp else 24.dp), tint = colors.onErrorContainer)
        }
        Box(Modifier.offset { IntOffset(offset.roundToInt(), 0) }
            // Opaco solo mientras se mueve, para que en reposo la fila se vea exactamente igual que antes.
            .then(if (offset != 0f) Modifier.background(colors.background) else Modifier)
            .draggable(rememberDraggableState { delta -> offset = (offset + delta).coerceIn(-width.toFloat(), 0f) }, Orientation.Horizontal,
                onDragStopped = {
                    if (swipeDeletes(offset, width)) {
                        animate(offset, -width.toFloat()) { value, _ -> offset = value }
                        delete()
                        // Si la fila sigue aquí (no se pudo borrar), vuelve a su sitio.
                        delay(400); offset = 0f
                    } else animate(offset, 0f) { value, _ -> offset = value }
                })) { content() }
    }
}
