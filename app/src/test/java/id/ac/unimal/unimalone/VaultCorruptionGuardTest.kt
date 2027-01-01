/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone

/**
 * Penjaga A-05: vault yang ada tetapi tidak dapat didekripsi tidak boleh ditimpa diam-diam
 * oleh save berikutnya (yang akan membaca "kosong" lalu menulis hanya entri baru).
 */

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.ApiKeyVault
import id.ac.unimal.unimalone.security.ExternalApiKey
import id.ac.unimal.unimalone.security.SecureCredentialStore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class VaultCorruptionGuardTest {

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun plantGarbage(fileName: String): ByteArray {
        val file = File(context().noBackupFilesDir, fileName)
        file.parentFile?.mkdirs()
        file.writeText("bukan-base64!!!:sampah-tidak-terdekripsi", Charsets.UTF_8)
        return file.readBytes()
    }

    @Test
    fun apiKeyVaultDoesNotOverwriteCorruptFile() {
        val before = plantGarbage("api_keys_vault.enc")
        val vault = ApiKeyVault(context())
        val entry = ExternalApiKey.entries.first()
        vault.getKey(entry) // attempt a read so corruption (if keystore path runs) is detected
        val saved = vault.saveKey(entry, "kunci-baru-uji")
        assertFalse("saveKey must refuse to overwrite an unreadable vault", saved)
        val file = File(context().noBackupFilesDir, "api_keys_vault.enc")
        assertArrayEquals(before, file.readBytes())
        file.delete()
    }

    @Test
    fun credentialStoreDoesNotOverwriteCorruptFile() {
        val before = plantGarbage("accounts_vault.enc")
        val store = SecureCredentialStore(context())
        val result = store.upsertAccount(
            id = null,
            service = AccountService.PORTAL,
            label = "label-uji",
            username = "pengguna-uji",
            password = "sandi-uji"
        )
        assertNull("upsertAccount must refuse to overwrite an unreadable vault", result)
        val file = File(context().noBackupFilesDir, "accounts_vault.enc")
        assertArrayEquals(before, file.readBytes())
        file.delete()
    }
}
