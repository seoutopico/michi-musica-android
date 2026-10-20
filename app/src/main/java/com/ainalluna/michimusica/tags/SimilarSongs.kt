package com.ainalluna.michimusica.tags

import kotlin.random.Random

/**
 * «Parecidas a esta»: cálculo local sobre las etiquetas, sin red. Mismo Ánimo 2, misma Energía 2,
 * mismo Género 1 y 1 por cada Momento compartido; entra lo que suma al menos [MUSIC_THRESHOLD].
 */
object SimilarSongs {
    const val MUSIC_THRESHOLD = 3
    const val PODCAST_THRESHOLD = 2

    val musicWeights: Map<TagDimension, Int> = mapOf(TagDimension.MOOD to 2, TagDimension.ENERGY to 2, TagDimension.GENRE to 1, TagDimension.MOMENT to 1)
    val podcastWeights: Map<TagDimension, Int> = mapOf(TagDimension.TOPIC to 2, TagDimension.TONE to 1)

    fun score(seed: Set<String>, other: Set<String>, weights: Map<TagDimension, Int> = musicWeights): Int =
        seed.intersect(other).sumOf { code -> TagVocabulary.byCode(code)?.dimension?.let { weights[it] } ?: 0 }

    /** Resumen legible de por qué entra: «Alegre · Media · Fiesta». */
    fun shared(seed: Set<String>, other: Set<String>): List<String> = TagVocabulary.sorted(seed.intersect(other)).map(TagVocabulary::label)

    /**
     * Candidatas ordenadas por puntos y, en empate, por [tieBreak] (posición en la ronda de Azar si la cola la contiene;
     * si no, un orden aleatorio determinista por semilla). La canción de referencia nunca se incluye.
     */
    fun <T> similar(
        seed: T, seedCodes: Set<String>, candidates: List<T>, tagsOf: (T) -> Set<String>,
        threshold: Int = MUSIC_THRESHOLD, weights: Map<TagDimension, Int> = musicWeights, tieBreak: (T) -> Int,
    ): List<T> {
        if (seedCodes.isEmpty()) return emptyList()
        return candidates.asSequence().filter { it != seed }
            .map { it to score(seedCodes, tagsOf(it), weights) }
            .filter { it.second >= threshold }
            .sortedWith(compareByDescending<Pair<T, Int>> { it.second }.thenBy { tieBreak(it.first) })
            .map { it.first }.toList()
    }

    /** Desempate determinista cuando la cola no contiene las candidatas: mismo orden para la misma semilla. */
    fun <T> seededOrder(seedId: String, items: List<T>): Map<T, Int> {
        val random = Random(seedId.hashCode())
        return items.shuffled(random).withIndex().associate { it.value to it.index }
    }
}
