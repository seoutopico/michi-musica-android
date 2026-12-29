package com.ainalluna.michimusica.playback

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.nio.ByteOrder

internal const val PREF_NORMALIZE_VOLUME = "normalize_volume"

/** Medidas guardadas en el móvil, una por audio. No se escribe nada en los archivos de música. */
class LoudnessStore internal constructor(val preferences: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("audio_loudness", Context.MODE_PRIVATE))

    fun get(id: String): Loudness? = parse(preferences.getString(id, null))?.first
    internal fun measuredSize(id: String): Long? = parse(preferences.getString(id, null))?.second
    internal fun put(id: String, loudness: Loudness, size: Long) = preferences.edit { putString(id, "${loudness.lufs}|${loudness.peakDb}|$size") }

    private fun parse(value: String?): Pair<Loudness, Long>? {
        val parts = value?.split('|') ?: return null
        if (parts.size != 3) return null
        return Loudness(parts[0].toFloatOrNull() ?: return null, parts[1].toFloatOrNull() ?: return null) to (parts[2].toLongOrNull() ?: return null)
    }
}

/** Decodifica un audio con los códecs de Android y mide su volumen. En audios largos bastan los primeros diez minutos. */
internal object LoudnessAnalyzer {
    private const val MAX_ANALYZED_US = 10L * 60L * 1_000_000L
    private const val TIMEOUT_US = 10_000L

    fun measure(context: Context, uri: Uri): Loudness? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return null
            val format = extractor.getTrackFormat(track)
            extractor.selectTrack(track)
            val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).also { codec = it }
            decoder.configure(format, null, null, 0)
            decoder.start()
            val info = MediaCodec.BufferInfo()
            var meter: LoudnessMeter? = null
            var float = false
            var chunk = FloatArray(0)
            var inputDone = false
            var idleAfterInput = 0
            while (true) {
                if (!inputDone) {
                    val input = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (input >= 0) {
                        val size = extractor.readSampleData(decoder.getInputBuffer(input)!!, 0)
                        if (size < 0 || extractor.sampleTime > MAX_ANALYZED_US) {
                            decoder.queueInputBuffer(input, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(input, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val output = decoder.dequeueOutputBuffer(info, TIMEOUT_US)
                if (output < 0) {
                    // Un decodificador que no avisa del final no debe dejar la medida esperando para siempre.
                    if (inputDone && ++idleAfterInput > 500) break
                    continue
                }
                idleAfterInput = 0
                if (info.size > 0) {
                    val current = meter ?: decoder.outputFormat.let { out ->
                        float = out.containsKey(MediaFormat.KEY_PCM_ENCODING) && out.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                        LoudnessMeter(out.getInteger(MediaFormat.KEY_SAMPLE_RATE), out.getInteger(MediaFormat.KEY_CHANNEL_COUNT)).also { meter = it }
                    }
                    val buffer = decoder.getOutputBuffer(output)!!
                    buffer.position(info.offset).limit(info.offset + info.size)
                    buffer.order(ByteOrder.nativeOrder())
                    val count: Int
                    if (float) {
                        val samples = buffer.asFloatBuffer()
                        count = samples.remaining()
                        if (chunk.size < count) chunk = FloatArray(count)
                        samples.get(chunk, 0, count)
                    } else {
                        val samples = buffer.asShortBuffer()
                        count = samples.remaining()
                        if (chunk.size < count) chunk = FloatArray(count)
                        for (index in 0 until count) chunk[index] = samples.get(index) / 32768f
                    }
                    current.add(chunk, count)
                }
                decoder.releaseOutputBuffer(output, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
            meter?.result()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}

/**
 * Mide en segundo plano, de uno en uno. Lo que está sonando o va a sonar pasa delante del resto de la biblioteca.
 * Un audio ya medido se salta mientras su tamaño no cambie; si se sustituye el archivo, se vuelve a medir.
 */
object LoudnessScanner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val queue = ArrayDeque<String>()
    private var worker: Job? = null

    fun request(context: Context, ids: List<String>, urgent: Boolean = false) {
        if (ids.isEmpty()) return
        val app = context.applicationContext
        synchronized(queue) {
            if (urgent) ids.asReversed().forEach { queue.remove(it); queue.addFirst(it) }
            else ids.forEach { if (it !in queue) queue.addLast(it) }
            if (worker?.isActive != true) worker = scope.launch { drain(app) }
        }
    }

    private fun drain(context: Context) {
        val store = LoudnessStore(context)
        while (true) {
            val id = synchronized(queue) { queue.removeFirstOrNull() ?: run { worker = null; return } }
            runCatching {
                val uri = Uri.parse(id)
                val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: return@runCatching
                if (size >= 0 && store.measuredSize(id) == size) return@runCatching
                // Lo que no se puede medir se guarda como NaN para no reintentarlo en cada arranque.
                store.put(id, LoudnessAnalyzer.measure(context, uri) ?: Loudness(Float.NaN, 0f), size)
            }
        }
    }
}
