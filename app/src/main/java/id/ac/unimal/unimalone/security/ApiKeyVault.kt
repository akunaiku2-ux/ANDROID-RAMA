/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.security

/**
 * Brankas AES-256-GCM berbasis Android Keystore khusus nyimpen API key eksternal user — anti hardcode di source code biar aman sentosa.
 */

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class ExternalApiKey(
    val id: String,
    val label: String,
    val description: String,
    val signupUrl: String,
    val isEmail: Boolean = false
) {
    OPENALEX_KEY(
        id = "openalex_api_key",
        label = "OpenAlex API Key",
        description = "Opsional (gratis) untuk kuota pencarian lebih besar",
        signupUrl = "https://openalex.org/settings/api"
    ),
    UNPAYWALL_EMAIL(
        id = "unpaywall_email",
        label = "Email Unpaywall",
        description = "Diperlukan untuk mencari PDF Open Access legal via DOI",
        signupUrl = "https://unpaywall.org/products/api",
        isEmail = true
    ),
    NCBI_KEY(
        id = "ncbi_api_key",
        label = "NCBI / PubMed Key",
        description = "Opsional (gratis) untuk menaikkan batas dari 3 ke 10 req/dtk",
        signupUrl = "https://ncbiinsights.ncbi.nlm.nih.gov/2017/11/02/new-api-keys-for-the-e-utilities/"
    ),
    SEMANTIC_SCHOLAR_KEY(
        id = "semantic_scholar_key",
        label = "Semantic Scholar Key",
        description = "Opsional untuk stabilitas 1 req/dtk tanpa HTTP 429",
        signupUrl = "https://www.semanticscholar.org/product/api#api-key-form"
    ),
    SPRINGER_KEY(
        id = "springer_api_key",
        label = "Springer Nature Key",
        description = "Key gratis (500 hits/hari) untuk Meta/Open Access API v2",
        signupUrl = "https://dev.springernature.com/"
    ),
    ELSEVIER_KEY(
        id = "elsevier_api_key",
        label = "Elsevier API Key",
        description = "Opsional untuk Scopus / ScienceDirect API resmi",
        signupUrl = "https://dev.elsevier.com/"
    ),
    ELSEVIER_INSTTOKEN(
        id = "elsevier_insttoken",
        label = "Elsevier InstToken",
        description = "Opsional bila kampus menyediakan token langganan Elsevier",
        signupUrl = "https://dev.elsevier.com/support.html"
    ),
    BPS_KEY(
        id = "bps_api_key",
        label = "BPS WebAPI Key",
        description = "Wajib untuk tabel, indikator strategis & rilis resmi BPS",
        signupUrl = "https://webapi.bps.go.id/developer/"
    )
}

/**
 * Hardware-backed AES-256-GCM encrypted store for user-provided optional API keys (BYOK).
 * Zero API keys are hardcoded or bundled with the application.
 */
class ApiKeyVault(private val context: Context) {

    private val keyAlias = "unimal_one_byok_api_key_v1"
    private val vaultFile: File
        get() = File(context.noBackupFilesDir, "api_keys_vault.enc")

    private val lock = Any()

    // A-05: an existing but undecryptable vault is "corrupted", never silently "empty".
    private var vaultCorrupted: Boolean = false

    fun isVaultCorrupted(): Boolean = synchronized(lock) { vaultCorrupted }

    private val isKeystoreReady: Boolean
        get() = try {
            val ks = KeyStore.getInstance("AndroidKeyStore")
            ks.load(null)
            true
        } catch (_: Exception) {
            false
        }

    fun getKey(apiKey: ExternalApiKey): String? = synchronized(lock) {
        val raw = readAllLocked()[apiKey.id]?.trim()
        raw?.takeIf { it.isNotEmpty() }
    }

    fun hasKey(apiKey: ExternalApiKey): Boolean = getKey(apiKey) != null

    fun configuredCount(): Int = synchronized(lock) {
        val map = readAllLocked()
        ExternalApiKey.entries.count { !map[it.id].isNullOrBlank() }
    }

    fun getAllMasked(): Map<ExternalApiKey, String> = synchronized(lock) {
        val map = readAllLocked()
        ExternalApiKey.entries.associateWith { entry ->
            val v = map[entry.id].orEmpty().trim()
            if (v.isEmpty()) "" else if (entry.isEmail) v else maskSecret(v)
        }
    }

    fun saveKey(apiKey: ExternalApiKey, value: String): Boolean = synchronized(lock) {
        if (!isKeystoreReady) return false
        val cleaned = value.trim()
        val current = readAllLocked().toMutableMap()
        // Never overwrite an undecryptable vault: that would destroy keys we failed to read.
        if (vaultCorrupted) return false
        if (cleaned.isEmpty()) {
            current.remove(apiKey.id)
        } else {
            current[apiKey.id] = cleaned
        }
        return writeAllLocked(current)
    }

    fun clearAll(): Boolean = synchronized(lock) {
        try {
            if (vaultFile.exists()) {
                vaultFile.writeBytes(ByteArray(vaultFile.length().toInt().coerceAtMost(4096)))
                vaultFile.delete()
            }
            vaultCorrupted = false
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun readAllLocked(): Map<String, String> {
        if (!isKeystoreReady || !vaultFile.exists() || vaultFile.length() == 0L) return emptyMap()
        return try {
            val content = vaultFile.readText(Charsets.UTF_8)
            val parts = content.split(":", limit = 2)
            if (parts.size != 2) {
                vaultCorrupted = true
                return emptyMap()
            }
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            val json = JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
            val out = linkedMapOf<String, String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = json.optString(k, "").trim()
                if (v.isNotEmpty()) out[k] = v
            }
            vaultCorrupted = false
            out
        } catch (_: Exception) {
            vaultCorrupted = true
            emptyMap()
        }
    }

    private fun writeAllLocked(values: Map<String, String>): Boolean {
        return try {
            val json = JSONObject()
            values.forEach { (k, v) -> json.put(k, v) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
            val encoded = "${Base64.encodeToString(iv, Base64.NO_WRAP)}:${Base64.encodeToString(encrypted, Base64.NO_WRAP)}"
            vaultFile.parentFile?.mkdirs()
            val tmp = File(vaultFile.parentFile, "${vaultFile.name}.tmp")
            tmp.writeText(encoded, Charsets.UTF_8)
            if (!tmp.renameTo(vaultFile)) {
                vaultFile.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        val existing = ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    companion object {
        fun maskSecret(secret: String): String {
            val clean = secret.trim()
            if (clean.length <= 6) return "••••••"
            return "${clean.take(3)}••••${clean.takeLast(3)}"
        }
    }
}
