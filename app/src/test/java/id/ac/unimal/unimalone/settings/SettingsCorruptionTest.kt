/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.settings

/**
 * File DataStore yang korup harus terdegradasi ke default aman, bukan crash-loop
 * saat aplikasi membaca pengaturan (A-09/A-11).
 */

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import id.ac.unimal.unimalone.domain.AppSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SettingsCorruptionTest {

    @Test
    // runBlocking (jam nyata): DataStore membaca file lewat IO nyata; runTest
    // memakai jam virtual yang bisa membuat withTimeout kedaluwarsa semu.
    fun corruptDataStoreFallsBackToDefaults() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.filesDir, "datastore/unimal_one_settings.preferences_pb")
        file.parentFile?.mkdirs()
        file.writeBytes(byteArrayOf(0x0A, 0xFF.toByte(), 0x00, 0x42, 0x13, 0x37))
        try {
            val repo = SettingsRepository(context)
            val first = withTimeout(30_000L) { repo.settings.first() }
            assertEquals(AppSettings(), first)
        } finally {
            file.delete()
        }
    }
}
