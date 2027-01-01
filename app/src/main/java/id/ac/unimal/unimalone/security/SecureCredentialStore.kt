/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.security

/**
 * Gudang akun kampus (RAMA/Portal) dengan codec terenkripsi AES-GCM biar password user aman di penyimpanan lokal tanpa pernah nyentuh backup cloud.
 */

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class AccountService(val displayName: String, val host: String) {
    PORTAL("Portal Akademik", "portal.unimal.ac.id"),
    RAMA("Repositori RAMA", "rama.unimal.ac.id")
}

/**
 * Public UI-safe projection — password is NEVER exposed in lists or state snapshots.
 */
data class AccountSummary(
    val id: String,
    val service: AccountService,
    val label: String,
    val username: String,
    val updatedAtMillis: Long,
    val isActive: Boolean
)

/**
 * Internal vault record persisted strictly inside AES-256-GCM encrypted ciphertext.
 */
internal data class VaultAccountRecord(
    val id: String,
    val service: AccountService,
    val label: String,
    val username: String,
    val password: String,
    val updatedAtMillis: Long
)

internal data class VaultPayload(
    val accounts: List<VaultAccountRecord> = emptyList(),
    val activePortalAccountId: String? = null,
    val activeRamaAccountId: String? = null
) {
    fun activeIdFor(service: AccountService): String? = when (service) {
        AccountService.PORTAL -> activePortalAccountId
        AccountService.RAMA -> activeRamaAccountId
    }

    fun withActiveId(service: AccountService, id: String?): VaultPayload = when (service) {
        AccountService.PORTAL -> copy(activePortalAccountId = id)
        AccountService.RAMA -> copy(activeRamaAccountId = id)
    }

    fun toSummaries(): List<AccountSummary> {
        return accounts.map { rec ->
            AccountSummary(
                id = rec.id,
                service = rec.service,
                label = rec.label,
                username = rec.username,
                updatedAtMillis = rec.updatedAtMillis,
                isActive = rec.id == activeIdFor(rec.service)
            )
        }.sortedWith(
            compareBy<AccountSummary> { it.service.ordinal }
                .thenByDescending { it.isActive }
                .thenByDescending { it.updatedAtMillis }
        )
    }
}

internal object AccountVaultCodec {
    fun encode(payload: VaultPayload): String {
        val root = JSONObject()
        root.put("v", 2)
        root.put("activePortalId", payload.activePortalAccountId ?: JSONObject.NULL)
        root.put("activeRamaId", payload.activeRamaAccountId ?: JSONObject.NULL)
        val arr = JSONArray()
        for (acc in payload.accounts) {
            arr.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("service", acc.service.name)
                    put("label", acc.label)
                    put("username", acc.username)
                    put("password", acc.password)
                    put("updatedAt", acc.updatedAtMillis)
                }
            )
        }
        root.put("accounts", arr)
        return root.toString()
    }

    fun decode(json: String): VaultPayload {
        return try {
            val root = JSONObject(json)
            val arr = root.optJSONArray("accounts") ?: JSONArray()
            val list = ArrayList<VaultAccountRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val serviceName = obj.optString("service")
                val service = AccountService.entries.firstOrNull { it.name == serviceName } ?: continue
                val username = obj.optString("username")
                val password = obj.optString("password")
                if (username.isBlank()) continue
                list.add(
                    VaultAccountRecord(
                        id = id,
                        service = service,
                        label = obj.optString("label").ifBlank { username },
                        username = username,
                        password = password,
                        updatedAtMillis = obj.optLong("updatedAt", 0L)
                    )
                )
            }
            val activePortal = root.optString("activePortalId").takeIf {
                it.isNotBlank() && it != "null" && list.any { acc -> acc.id == it && acc.service == AccountService.PORTAL }
            } ?: list.firstOrNull { it.service == AccountService.PORTAL }?.id

            val activeRama = root.optString("activeRamaId").takeIf {
                it.isNotBlank() && it != "null" && list.any { acc -> acc.id == it && acc.service == AccountService.RAMA }
            } ?: list.firstOrNull { it.service == AccountService.RAMA }?.id

            VaultPayload(
                accounts = list,
                activePortalAccountId = activePortal,
                activeRamaAccountId = activeRama
            )
        } catch (_: Exception) {
            VaultPayload()
        }
    }
}

class SecureCredentialStore(private val context: Context) {
    private val keyAlias = "unimal_one_portal_cred_key_v1"
    private val vaultFile: File
        get() = File(context.noBackupFilesDir, "accounts_vault.enc")
    private val legacyStoreFile: File
        get() = File(context.noBackupFilesDir, "portal_cred.enc")

    private val lock = Any()

    // A-05: an existing but undecryptable vault is "corrupted", never silently "empty".
    private var vaultCorrupted: Boolean = false

    fun isVaultCorrupted(): Boolean = synchronized(lock) { vaultCorrupted }

    val isPlatformKeystoreAvailable: Boolean
        get() = try {
            val ks = KeyStore.getInstance("AndroidKeyStore")
            ks.load(null)
            true
        } catch (_: Exception) {
            false
        }

    fun hasStoredCredential(): Boolean = synchronized(lock) {
        (vaultFile.exists() && vaultFile.length() > 0) ||
            (legacyStoreFile.exists() && legacyStoreFile.length() > 0)
    }

    /**
     * Backward-compatible single save targeting the Portal service.
     */
    fun saveCredential(username: String, password: String): Boolean {
        return upsertAccount(
            id = null,
            service = AccountService.PORTAL,
            label = username.trim(),
            username = username,
            password = password,
            makeActive = true
        ) != null
    }

    fun listAccounts(): List<AccountSummary> = synchronized(lock) {
        readVaultLocked().toSummaries()
    }

    fun upsertAccount(
        id: String?,
        service: AccountService,
        label: String,
        username: String,
        password: String,
        makeActive: Boolean = true
    ): AccountSummary? = synchronized(lock) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || !isPlatformKeystoreAvailable) return null
        val existingVault = readVaultLocked()
        // Never overwrite an undecryptable vault: that would destroy accounts we failed to read.
        if (vaultCorrupted) return null
        val existingRecord = if (id != null) existingVault.accounts.firstOrNull { it.id == id } else null
        // Allow editing label/username while leaving password blank to keep existing secret
        val resolvedPassword = if (password.isEmpty() && existingRecord != null) {
            existingRecord.password
        } else {
            password
        }
        if (resolvedPassword.isEmpty()) return null

        val recordId = existingRecord?.id ?: UUID.randomUUID().toString()
        val cleanLabel = label.trim().ifBlank { cleanUser }
        val newRecord = VaultAccountRecord(
            id = recordId,
            service = service,
            label = cleanLabel,
            username = cleanUser,
            password = resolvedPassword,
            updatedAtMillis = System.currentTimeMillis()
        )
        val updatedList = existingVault.accounts
            .filterNot { it.id == recordId }
            .plus(newRecord)

        var nextPayload = existingVault.copy(accounts = updatedList)
        val currentActive = nextPayload.activeIdFor(service)
        if (makeActive || currentActive == null || updatedList.none { it.id == currentActive && it.service == service }) {
            nextPayload = nextPayload.withActiveId(service, recordId)
        }
        if (!writeVaultLocked(nextPayload)) return null
        nextPayload.toSummaries().firstOrNull { it.id == recordId }
    }

    fun setActiveAccount(service: AccountService, accountId: String): Boolean = synchronized(lock) {
        val payload = readVaultLocked()
        if (vaultCorrupted) return false
        if (payload.accounts.none { it.id == accountId && it.service == service }) return false
        return writeVaultLocked(payload.withActiveId(service, accountId))
    }

    fun deleteAccount(accountId: String): Boolean = synchronized(lock) {
        val payload = readVaultLocked()
        val target = payload.accounts.firstOrNull { it.id == accountId } ?: return false
        val remaining = payload.accounts.filterNot { it.id == accountId }
        val nextActive = if (payload.activeIdFor(target.service) == accountId) {
            remaining.firstOrNull { it.service == target.service }?.id
        } else {
            payload.activeIdFor(target.service)
        }
        val nextPayload = payload.copy(accounts = remaining).withActiveId(target.service, nextActive)
        if (remaining.isEmpty()) {
            clearCredentialsLocked()
            return true
        }
        return writeVaultLocked(nextPayload)
    }

    /**
     * Reads the decrypted password transiently for explicit user copy action only.
     * Callers must never log or retain the returned value.
     */
    fun getSecretForCopy(accountId: String): Pair<String, String>? = synchronized(lock) {
        val rec = readVaultLocked().accounts.firstOrNull { it.id == accountId } ?: return null
        rec.username to rec.password
    }

    /**
     * Reads the active account credentials transiently for explicit HTTPS authentication.
     * Callers must never log or persist the returned values.
     */
    fun getActiveAccountCredentials(service: AccountService): Triple<String, String, String>? = synchronized(lock) {
        val payload = readVaultLocked()
        val activeId = payload.activeIdFor(service) ?: return null
        val rec = payload.accounts.firstOrNull { it.id == activeId && it.service == service } ?: return null
        Triple(rec.label, rec.username, rec.password)
    }

    fun clearCredentials() = synchronized(lock) {
        clearCredentialsLocked()
    }

    private fun clearCredentialsLocked() {
        try {
            listOf(vaultFile, legacyStoreFile).forEach { file ->
                if (file.exists()) {
                    file.writeBytes(ByteArray(file.length().toInt().coerceAtMost(4096)))
                    file.delete()
                }
            }
            val ks = KeyStore.getInstance("AndroidKeyStore")
            ks.load(null)
            if (ks.containsAlias(keyAlias)) {
                ks.deleteEntry(keyAlias)
            }
            vaultCorrupted = false
        } catch (_: Exception) {
            // Best-effort secure wipe without leaking details
        }
    }

    private fun readVaultLocked(): VaultPayload {
        if (!isPlatformKeystoreAvailable) return VaultPayload()
        // Prefer v2 multi-account vault
        if (vaultFile.exists() && vaultFile.length() > 0) {
            val decrypted = decryptText(vaultFile) ?: run {
                vaultCorrupted = true
                return VaultPayload()
            }
            val decoded = AccountVaultCodec.decode(decrypted)
            vaultCorrupted = false
            return decoded
        }
        // Seamless one-time migration from legacy single-account file if present
        if (legacyStoreFile.exists() && legacyStoreFile.length() > 0) {
            val legacy = decryptText(legacyStoreFile) ?: run {
                vaultCorrupted = true
                return VaultPayload()
            }
            val lines = legacy.split("\n", limit = 2)
            if (lines.size == 2 && lines[0].isNotBlank() && lines[1].isNotEmpty()) {
                val id = UUID.randomUUID().toString()
                val migrated = VaultPayload(
                    accounts = listOf(
                        VaultAccountRecord(
                            id = id,
                            service = AccountService.PORTAL,
                            label = lines[0].trim(),
                            username = lines[0].trim(),
                            password = lines[1],
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    ),
                    activePortalAccountId = id
                )
                if (writeVaultLocked(migrated)) {
                    legacyStoreFile.writeBytes(ByteArray(legacyStoreFile.length().toInt().coerceAtMost(4096)))
                    legacyStoreFile.delete()
                    vaultCorrupted = false
                }
                return migrated
            }
        }
        return VaultPayload()
    }

    private fun writeVaultLocked(payload: VaultPayload): Boolean {
        return try {
            val key = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val plainBytes = AccountVaultCodec.encode(payload).toByteArray(Charsets.UTF_8)
            val encrypted = cipher.doFinal(plainBytes)
            val encoded = "${Base64.encodeToString(iv, Base64.NO_WRAP)}:${Base64.encodeToString(encrypted, Base64.NO_WRAP)}"
            vaultFile.parentFile?.mkdirs()
            val tmpFile = File(vaultFile.parentFile, "${vaultFile.name}.tmp")
            tmpFile.writeText(encoded, Charsets.UTF_8)
            if (!tmpFile.renameTo(vaultFile)) {
                vaultFile.writeText(encoded, Charsets.UTF_8)
                tmpFile.delete()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun decryptText(file: File): String? {
        return try {
            val content = file.readText(Charsets.UTF_8)
            val parts = content.split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val key = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        val existing = ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
