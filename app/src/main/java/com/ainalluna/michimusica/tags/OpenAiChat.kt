package com.ainalluna.michimusica.tags

import com.ainalluna.michimusica.security.readBoundedText

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * Cliente mínimo de Chat Completions con salidas estructuradas (`json_schema` estricto). Se usa solo al pulsar,
 * con tiempos de espera, respuesta acotada y mensajes de error en lenguaje claro que nunca incluyen la clave ni el cuerpo.
 * Las partes puras ([body], [extract], [message]) se prueban sin red.
 */
internal object OpenAiChat {
    const val ENDPOINT = "https://api.openai.com/v1/chat/completions"
    const val USER_AGENT = "Michi-Musica-Android/1.17 (private local player)"
    const val MAX_RESPONSE = 200_000
    const val CONNECT_TIMEOUT = 15_000
    const val READ_TIMEOUT = 90_000
    /** Esfuerzo de razonamiento para los modelos que lo admiten (petición de Aina: bajo). */
    const val REASONING_EFFORT = "low"

    /** Solo las familias antiguas aceptan `temperature`; los modelos de razonamiento y los nuevos (gpt-5, gpt-6, o*) la rechazan. */
    fun supportsTemperature(model: String): Boolean = model.startsWith("gpt-4") || model.startsWith("gpt-3.5")

    fun body(model: String, system: String, user: String, schemaName: String, schema: Map<String, Any?>, maxTokens: Int): String {
        val root = linkedMapOf<String, Any?>(
            "model" to model,
            "store" to false,
            "max_completion_tokens" to maxTokens,
            "messages" to listOf(mapOf("role" to "system", "content" to system), mapOf("role" to "user", "content" to user)),
            "response_format" to mapOf("type" to "json_schema", "json_schema" to mapOf("name" to schemaName, "strict" to true, "schema" to schema)),
        )
        if (supportsTemperature(model)) root["temperature"] = 0
        else root["reasoning_effort"] = REASONING_EFFORT // clasificar etiquetas no necesita razonar largo; así responde rápido y barato
        return MiniJson.write(root)
    }

    /** Contenido JSON del primer mensaje. Lanza con mensaje claro si la respuesta llegó cortada, rechazada o malformada. */
    fun extract(responseBody: String): String {
        val root = runCatching { MiniJson.parse(responseBody).asJsonObject() }.getOrNull() ?: throw IllegalArgumentException("La respuesta de la IA no se pudo leer.")
        val choice = root["choices"].asJsonArray()?.firstOrNull().asJsonObject() ?: throw IllegalArgumentException("La IA no devolvió ninguna respuesta.")
        if (choice["finish_reason"].asJsonString() == "length") throw IllegalArgumentException("La respuesta de la IA llegó incompleta. Prueba con menos canciones.")
        val message = choice["message"].asJsonObject() ?: throw IllegalArgumentException("La respuesta de la IA no tiene contenido.")
        message["refusal"].asJsonString()?.takeIf { it.isNotBlank() }?.let { throw IllegalArgumentException("La IA ha rechazado la petición.") }
        return message["content"].asJsonString()?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("La respuesta de la IA llegó vacía.")
    }

    fun message(code: Int, model: String): String = when (code) {
        401 -> "La clave no es válida o se ha revocado. Revísala en Ajustes › Etiquetas e IA."
        403 -> "Tu cuenta de OpenAI no tiene acceso a este modelo."
        404, 400 -> "El modelo configurado ($model) no está disponible. Cámbialo en Ajustes › Etiquetas e IA."
        429 -> "OpenAI ha limitado las peticiones o no queda saldo. Espera un minuto o revisa tu cuenta."
        in 500..599 -> "OpenAI no responde ahora mismo. Inténtalo más tarde."
        else -> "OpenAI respondió con un error ($code). Inténtalo de nuevo."
    }

    fun networkMessage(failure: Throwable): String = when (failure) {
        is UnknownHostException -> "No hay conexión a internet."
        is SocketTimeoutException -> "La IA tarda demasiado en responder. Inténtalo de nuevo."
        is IllegalArgumentException -> failure.message ?: "La respuesta de la IA no es válida."
        is java.io.IOException -> "No se pudo conectar con OpenAI. Comprueba la conexión."
        else -> "No se pudo completar la petición a la IA."
    }

    /** POST con la clave en cabecera. Devuelve el contenido JSON del mensaje o lanza [IllegalArgumentException] con mensaje para la persona. */
    suspend fun complete(apiKey: String, model: String, system: String, user: String, schemaName: String, schema: Map<String, Any?>, maxTokens: Int): String =
        withContext(Dispatchers.IO) {
            val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT; readTimeout = READ_TIMEOUT
                requestMethod = "POST"; doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body(model, system, user, schemaName, schema, maxTokens)) }
                val code = connection.responseCode
                if (code !in 200..299) {
                    runCatching { connection.errorStream?.bufferedReader()?.use { it.readBoundedText(20_000) } } // consumir sin exponer
                    throw IllegalArgumentException(message(code, model))
                }
                val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readBoundedText(MAX_RESPONSE) }
                extract(text)
            } catch (failure: IllegalArgumentException) {
                throw failure
            } catch (failure: Exception) {
                if (failure is kotlinx.coroutines.CancellationException) throw failure
                throw IllegalArgumentException(networkMessage(failure), failure)
            } finally {
                connection.disconnect()
            }
        }
}
