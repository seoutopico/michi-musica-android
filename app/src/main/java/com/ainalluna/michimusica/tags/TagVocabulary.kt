package com.ainalluna.michimusica.tags

/** Qué clase de audio describe una dimensión. Música y podcasts tienen vocabularios separados. */
enum class TagKind { MUSIC, PODCAST }

/** Una dimensión cerrada. `single` = una sola etiqueta por audio (Energía, Ánimo, Género, Tema, Tono); Momento admite varias. */
enum class TagDimension(val code: Char, val label: String, val single: Boolean, val kind: TagKind) {
    ENERGY('E', "Energía", true, TagKind.MUSIC),
    MOOD('A', "Ánimo", true, TagKind.MUSIC),
    MOMENT('M', "Momento", false, TagKind.MUSIC),
    GENRE('G', "Género", true, TagKind.MUSIC),
    TOPIC('T', "Tema", true, TagKind.PODCAST),
    TONE('O', "Tono", true, TagKind.PODCAST),
}

/** Una etiqueta del vocabulario. `headerLabel` es la forma usada en cabeceras («Tranquila y Para dormir»). */
data class TagDef(val code: String, val label: String, val dimension: TagDimension, val headerLabel: String = label)

/**
 * Vocabulario cerrado versionado (MMA-046). Los códigos son estables y es lo único que viaja al archivo
 * de etiquetas y a la IA; las palabras visibles pueden cambiar sin reetiquetar.
 */
object TagVocabulary {
    const val VERSION = 1

    val all: List<TagDef> = listOf(
        TagDef("E1", "Tranquila", TagDimension.ENERGY), TagDef("E2", "Media", TagDimension.ENERGY, "Energía media"), TagDef("E3", "Alta", TagDimension.ENERGY, "Energía alta"),
        TagDef("A1", "Alegre", TagDimension.MOOD), TagDef("A2", "Melancólica", TagDimension.MOOD), TagDef("A3", "Relajante", TagDimension.MOOD),
        TagDef("A4", "Intensa", TagDimension.MOOD), TagDef("A5", "Romántica", TagDimension.MOOD), TagDef("A6", "Festiva", TagDimension.MOOD),
        TagDef("M1", "Dormir", TagDimension.MOMENT, "Para dormir"), TagDef("M2", "Concentrarse", TagDimension.MOMENT, "Para concentrarse"),
        TagDef("M3", "Moverse", TagDimension.MOMENT, "Para moverse"), TagDef("M4", "Fiesta", TagDimension.MOMENT, "Para la fiesta"),
        TagDef("M5", "Viaje", TagDimension.MOMENT, "Para el viaje"),
        TagDef("G1", "Pop", TagDimension.GENRE), TagDef("G2", "Rock", TagDimension.GENRE), TagDef("G3", "Indie", TagDimension.GENRE),
        TagDef("G4", "Electrónica", TagDimension.GENRE), TagDef("G5", "Urbano", TagDimension.GENRE), TagDef("G6", "Latina", TagDimension.GENRE),
        TagDef("G7", "Clásica", TagDimension.GENRE), TagDef("G8", "Jazz y soul", TagDimension.GENRE), TagDef("G9", "Folk y cantautor", TagDimension.GENRE),
        TagDef("G10", "Banda sonora", TagDimension.GENRE), TagDef("G11", "Infantil", TagDimension.GENRE), TagDef("G12", "Otros", TagDimension.GENRE, "Otros géneros"),
        TagDef("T1", "Actualidad", TagDimension.TOPIC), TagDef("T2", "Misterio", TagDimension.TOPIC), TagDef("T3", "Ciencia", TagDimension.TOPIC),
        TagDef("T4", "Historia", TagDimension.TOPIC), TagDef("T5", "Humor", TagDimension.TOPIC), TagDef("T6", "Entrevistas", TagDimension.TOPIC),
        TagDef("T7", "Sucesos", TagDimension.TOPIC), TagDef("T8", "Tecnología", TagDimension.TOPIC), TagDef("T9", "Cultura", TagDimension.TOPIC),
        TagDef("T10", "Bienestar", TagDimension.TOPIC),
        TagDef("O1", "Serio", TagDimension.TONE, "Tono serio"), TagDef("O2", "Divulgativo", TagDimension.TONE), TagDef("O3", "Humor", TagDimension.TONE, "Con humor"),
    )

    private val byCode: Map<String, TagDef> = all.associateBy { it.code }
    private val order: Map<String, Int> = all.mapIndexed { index, def -> def.code to index }.toMap()

    fun byCode(code: String): TagDef? = byCode[code]
    fun label(code: String): String = byCode[code]?.label ?: code
    fun headerLabel(code: String): String = byCode[code]?.headerLabel ?: code
    fun dimensions(kind: TagKind): List<TagDimension> = TagDimension.entries.filter { it.kind == kind }
    fun of(dimension: TagDimension): List<TagDef> = all.filter { it.dimension == dimension }
    fun codes(kind: TagKind): List<String> = all.filter { it.dimension.kind == kind }.map { it.code }
    fun kindOf(code: String): TagKind? = byCode[code]?.dimension?.kind

    /** Orden estable del vocabulario, para mostrar etiquetas siempre en el mismo orden. */
    fun sorted(codes: Collection<String>): List<String> = codes.filter { it in byCode }.sortedBy { order.getValue(it) }

    /**
     * Conserva solo códigos conocidos del tipo indicado y, en las dimensiones de una sola etiqueta,
     * la primera según el orden del vocabulario. Cualquier lectura externa (archivo, IA) pasa por aquí.
     */
    fun sanitize(codes: Collection<String>, kind: TagKind): Set<String> {
        val known = sorted(codes.toSet()).filter { kindOf(it) == kind }
        val result = LinkedHashSet<String>()
        val takenSingle = mutableSetOf<TagDimension>()
        known.forEach { code ->
            val dimension = byCode.getValue(code).dimension
            if (dimension.single) { if (takenSingle.add(dimension)) result.add(code) } else result.add(code)
        }
        return result
    }

    fun validMusic(codes: Collection<String>): Set<String> = sanitize(codes, TagKind.MUSIC)
    fun validPodcast(codes: Collection<String>): Set<String> = sanitize(codes, TagKind.PODCAST)

    /** Cambia una selección al tocar un chip: en dimensiones únicas sustituye; en múltiples alterna. */
    fun toggle(selection: Set<String>, code: String): Set<String> {
        val def = byCode[code] ?: return selection
        return if (code in selection) selection - code
        else if (def.dimension.single) selection.filterNot { byCode[it]?.dimension == def.dimension }.toSet() + code
        else selection + code
    }
}
