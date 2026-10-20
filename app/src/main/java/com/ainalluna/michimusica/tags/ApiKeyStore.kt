package com.ainalluna.michimusica.tags

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Clave de OpenAI de la persona, cifrada con una clave AES del Android Keystore (nunca en claro, nunca en registros).
 * Si el Keystore no está disponible no se guarda nada: es preferible no tener IA a guardar la clave sin cifrar.
 */
class ApiKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("michi_secrets", Context.MODE_PRIVATE)

    fun hasKey(): Boolean = prefs.contains(PREF_KEY)

    /** Clave descifrada o `null` si no hay o no se puede descifrar (por ejemplo, Keystore reiniciado). */
    fun load(): String? {
        val stored = prefs.getString(PREF_KEY, null) ?: return null
        return runCatching {
            val (iv, payload) = stored.split(':', limit = 2).let { Base64.decode(it[0], Base64.NO_WRAP) to Base64.decode(it[1], Base64.NO_WRAP) }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(payload), Charsets.UTF_8)
        }.getOrNull()
    }

    /** Valida y guarda. Lanza [IllegalArgumentException] con un mensaje claro si la clave no parece válida o no se puede cifrar. */
    fun save(raw: String) {
        val key = validate(raw) ?: throw IllegalArgumentException("Esa clave no parece de OpenAI. Empieza por «sk-» y no lleva espacios.")
        val cipher = runCatching { Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) } }
            .getOrElse { throw IllegalArgumentException("Este dispositivo no permite guardar la clave de forma segura.") }
        val payload = cipher.doFinal(key.toByteArray(Charsets.UTF_8))
        prefs.edit { putString(PREF_KEY, Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(payload, Base64.NO_WRAP)) }
    }

    fun clear() { prefs.edit { remove(PREF_KEY) } }

    /** Modelo configurable sin secreto: por defecto el más barato con salidas estructuradas. */
    var model: String
        get() = prefs.getString(PREF_MODEL, null)?.takeIf { validModel(it) } ?: DEFAULT_MODEL
        set(value) { prefs.edit { if (validModel(value)) putString(PREF_MODEL, value.trim()) else remove(PREF_MODEL) } }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        return generator.generateKey()
    }

    companion object {
        private const val KEYSTORE = "AndroidKeyStore"
        private const val ALIAS = "michi_openai_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREF_KEY = "openai_key_v1"
        private const val PREF_MODEL = "openai_model"
        const val DEFAULT_MODEL = "gpt-4.1-nano"
        private val keyShape = Regex("^sk-[A-Za-z0-9_-]{17,253}$")
        private val modelShape = Regex("^[A-Za-z0-9._-]{3,64}$")

        /** Devuelve la clave limpia o `null` si no tiene la forma esperada. */
        fun validate(raw: String): String? = raw.trim().takeIf { keyShape.matches(it) }
        fun validModel(raw: String): Boolean = modelShape.matches(raw.trim())
        /** «sk-…a1b2»: suficiente para reconocerla sin mostrarla. */
        fun masked(key: String): String = if (key.length < 8) "sk-…" else "sk-…" + key.takeLast(4)
    }
}
