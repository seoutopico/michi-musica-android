package com.ainalluna.michimusica.tags

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable

/**
 * Chip de etiqueta. Sin relleno en reposo (fila abierta), relleno en el acento al seleccionar,
 * y borde discontinuo para «sugerido, aún no aplicado» (coincidencia de búsqueda o propuesta de la IA).
 */
@Composable
fun TagChip(
    label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    suggested: Boolean = false, count: Int? = null, enabled: Boolean = true, role: Role = Role.Checkbox,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    val outline = colors.outline.copy(alpha = if (enabled) .7f else .3f)
    val content = when {
        !enabled -> colors.onSurface.copy(alpha = .38f)
        selected -> colors.onPrimary
        suggested -> colors.primary
        else -> colors.onSurface
    }
    val stroke = colors.primary
    Box(modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.clip(shape)
                .then(if (selected) Modifier.background(colors.primary, shape) else Modifier)
                .then(if (!selected && !suggested) Modifier.border(1.dp, outline, shape) else Modifier)
                .then(if (suggested && !selected) Modifier.drawBehind {
                    drawRoundRect(stroke, cornerRadius = CornerRadius(size.height / 2), style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
                } else Modifier)
                .toggleable(selected, enabled = enabled, role = role, onValueChange = { onClick() })
                .semantics { stateDescription = listOfNotNull(if (suggested && !selected) "sugerida" else null, count?.let { "$it ${if (it == 1) "elemento" else "elementos"}" }).joinToString(", ") }
                .heightIn(min = 34.dp).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = content, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            if (count != null) Text("$count", Modifier.padding(start = 6.dp), color = content.copy(alpha = .75f), fontSize = 13.sp)
        }
    }
}

/** Chip de acción («Todas…», «Más») en el color del acento, sin contorno. */
@Composable
fun TagActionChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
        Text(label, Modifier.clip(RoundedCornerShape(50)).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 34.dp).padding(horizontal = 12.dp, vertical = 6.dp).wrapContentHeight(),
            color = if (enabled) colors.primary else colors.onSurface.copy(alpha = .38f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Fila desplazable bajo el campo de búsqueda: las etiquetas más usadas, las seleccionadas primero, y «Todas…».
 * No aparece si no hay nada etiquetado.
 */
@Composable
fun TagChipRow(
    codes: List<String>, selected: Set<String>, counts: Map<String, Int>, onToggle: (String) -> Unit, onMore: () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true,
) {
    val ordered = TagVocabulary.sorted(selected).filter { it !in codes } + codes.sortedByDescending { it in selected }
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        // Fuera de su grupo, la etiqueta necesita contexto: «Energía alta» y «Para dormir» en vez de «Alta» y «Dormir».
        ordered.forEach { code ->
            TagChip(TagVocabulary.headerLabel(code), code in selected, { onToggle(code) }, enabled = enabled,
                count = if (code in selected) null else counts[code])
        }
        TagActionChip("Todas…", onMore, enabled = enabled)
    }
}
