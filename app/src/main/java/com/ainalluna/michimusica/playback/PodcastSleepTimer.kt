package com.ainalluna.michimusica.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SleepChoice(val minutes: Int = 0) {
    OFF, END, FIFTEEN(15), THIRTY(30), FORTY_FIVE(45);

    /** Etiqueta de la hoja; «Fin» se adapta a episodio o canción (MMA-049). */
    fun label(podcast: Boolean): String = when (this) {
        OFF -> "Desactivado"
        END -> if (podcast) "Fin del episodio" else "Fin de la canción"
        else -> "$minutes minutos"
    }
}

/** [podcast]: tipo de audio con el que se activó; cambiar de música a podcasts o viceversa cancela el plan, como antes. */
data class SleepPlan(val choice: SleepChoice = SleepChoice.OFF, val deadline: Long = 0, val episodeId: String = "", val podcast: Boolean = true) {
    val active get() = choice != SleepChoice.OFF
    fun remaining(now: Long): Long = (deadline - now).coerceAtLeast(0)
    fun expired(now: Long): Boolean = choice.minutes > 0 && now >= deadline
    fun cancelFor(id: String?, podcast: Boolean): Boolean = active &&
        (id == null || podcast != this.podcast || (choice == SleepChoice.END && id != episodeId))

    companion object {
        fun start(choice: SleepChoice, episodeId: String, now: Long, podcast: Boolean = true): SleepPlan {
            if (choice == SleepChoice.OFF) return SleepPlan()
            require(episodeId.isNotBlank())
            return SleepPlan(choice, if (choice.minutes > 0) now + choice.minutes * 60_000L else 0L, episodeId, podcast)
        }
    }
}

data class SleepTimerDisplay(val choice: SleepChoice = SleepChoice.OFF, val remainingMs: Long = 0, val podcast: Boolean = true) {
    val active get() = choice != SleepChoice.OFF
    private val countdown: String get() = ((remainingMs + 999) / 1000).let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" }
    val label: String get() = when (choice) {
        SleepChoice.OFF -> "Temporizador"
        SleepChoice.END -> choice.label(podcast)
        else -> countdown
    }
    /** Etiqueta corta bajo el icono de la fila de modos de Ahora suena; «Temporizador» no cabe en un cuarto de fila (Aina, 20 de octubre). */
    val shortLabel: String get() = when (choice) {
        SleepChoice.OFF -> "Dormir"
        SleepChoice.END -> "Al final"
        else -> countdown
    }
}

/** Same-process UI bridge; the playback service owns the clock and every player mutation. */
object PodcastSleepTimer {
    private val mutable = MutableStateFlow(SleepTimerDisplay())
    val state = mutable.asStateFlow()
    internal var select: ((SleepChoice) -> Boolean)? = null
    fun choose(choice: SleepChoice): Boolean = select?.invoke(choice) ?: false
    internal fun publish(plan: SleepPlan, now: Long) {
        mutable.value = SleepTimerDisplay(plan.choice, if (plan.choice.minutes > 0) plan.remaining(now) else 0, plan.podcast)
    }
}
