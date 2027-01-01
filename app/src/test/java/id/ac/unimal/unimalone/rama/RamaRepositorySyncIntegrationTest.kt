/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.database.DiagnosticLogger
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.domain.SyncMode
import id.ac.unimal.unimalone.network.HttpClientFactory
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * F21: end-to-end `runSync` against a local MockWebServer (ListSets ->
 * ListRecords pages -> Room). Exercises the real parser, persistence,
 * tombstone handling, and checkpointing; only the transport is faked.
 * The endpoint/client seams default to production behavior.
 */
@RunWith(RobolectricTestRunner::class)
class RamaRepositorySyncIntegrationTest {

    private val listSetsXml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
          <ListSets>
            <set><setSpec>7374617475733D707562</setSpec><setName>pub</setName></set>
          </ListSets>
        </OAI-PMH>
    """.trimIndent()

    private val pageWithTokenXml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
          <ListRecords>
            <record>
              <header>
                <identifier>oai::42</identifier>
                <datestamp>2026-10-01T08:00:00Z</datestamp>
                <setSpec>7374617475733D707562</setSpec>
              </header>
              <metadata>
                <uketd_dc:uketddc xmlns:uketd_dc="http://naca.central.cranfield.ac.uk/ethos-oai/2.0/uketd_dc/"
                    xmlns:dc="http://purl.org/dc/elements/1.1/"
                    xmlns:dcterms="http://purl.org/dc/terms/"
                    xmlns:uketdterms="http://naca.central.cranfield.ac.uk/ethos-oai/2.0/uketd_dc/">
                  <dc:title>Analisis Sistem Energi Surya</dc:title>
                  <dc:creator>Andi Wijaya</dc:creator>
                  <uketdterms:department>KODEPRODI21101#S2_Teknik_Energi_Terbarukan</uketdterms:department>
                  <uketdterms:qualificationlevel>S2</uketdterms:qualificationlevel>
                  <dcterms:issued>2026</dcterms:issued>
                  <dcterms:abstract>Abstrak uji integrasi.</dcterms:abstract>
                  <dc:identifier>https://rama.unimal.ac.id/42/1/full_text.pdf</dc:identifier>
                  <dcterms:accessRights>open</dcterms:accessRights>
                </uketd_dc:uketddc>
              </metadata>
            </record>
            <record>
              <header status="deleted">
                <identifier>oai::99</identifier>
                <datestamp>2026-10-02T00:00:00Z</datestamp>
              </header>
            </record>
            <resumptionToken expirationDate="2026-12-30T00:00:00Z" completeListSize="2">tok123</resumptionToken>
          </ListRecords>
        </OAI-PMH>
    """.trimIndent()

    private val emptyLastPageXml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
          <ListRecords>
          </ListRecords>
        </OAI-PMH>
    """.trimIndent()

    private val oaiErrorXml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
          <error code="badArgument">bad verb</error>
        </OAI-PMH>
    """.trimIndent()

    private fun xmlResponse(body: String): MockResponse =
        MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "text/xml; charset=utf-8")
            .setBody(body)

    private class Harness(
        val db: UnimalDatabase,
        val server: MockWebServer,
        val repository: RamaRepository
    )

    private fun harness(): Harness {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, UnimalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val server = MockWebServer()
        server.start()
        val endpoint = server.url("/oai").toString()
        val repository = RamaRepository(
            database = db,
            httpFactory = HttpClientFactory(),
            diagnosticLogger = DiagnosticLogger(db.storageDao()),
            oaiEndpoint = endpoint,
            httpClientOverride = OkHttpClient()
        )
        return Harness(db, server, repository)
    }

    @Test
    fun runSync_persistsRecordsTombstoneAndCheckpoint()  {
        runTest {
        val h = harness()
        try {
            h.server.enqueue(xmlResponse(listSetsXml))
            h.server.enqueue(xmlResponse(pageWithTokenXml))
            h.server.enqueue(xmlResponse(emptyLastPageXml))

            val result = h.repository.runSync(SyncMode.QUICK_90_DAYS, delayMs = 0L)

            assertTrue("expected Success, got $result", result is AppResult.Success)
            val dao = h.db.ramaDao()
            val live = dao.getByOaiId("oai::42")
            assertNotNull("live record must be persisted", live)
            assertFalse(live!!.isDeleted)
            val tombstone = dao.getByOaiId("oai::99")
            assertTrue(
                "deleted record must be tombstoned or absent",
                tombstone == null || tombstone.isDeleted
            )
            assertNotNull("sync checkpoint must be saved", dao.getSyncState())
            assertEquals(3, h.server.requestCount)
            // Resumption token must be sent on the follow-up request.
            assertTrue(h.server.takeRequest().path.orEmpty().contains("verb=ListSets"))
            assertTrue(h.server.takeRequest().path.orEmpty().contains("metadataPrefix"))
            assertTrue(h.server.takeRequest().path.orEmpty().contains("resumptionToken=tok123"))
        } finally {
            h.server.shutdown()
            h.db.close()
        }
    }
    }

    @Test
    fun runSync_oaiErrorOnFirstPageFailsWithoutPersisting()  {
        runTest {
        val h = harness()
        try {
            h.server.enqueue(xmlResponse(listSetsXml))
            h.server.enqueue(xmlResponse(oaiErrorXml))

            val result = h.repository.runSync(SyncMode.QUICK_90_DAYS, delayMs = 0L)

            assertTrue("expected Failure, got $result", result is AppResult.Failure)
            assertNull(h.db.ramaDao().getByOaiId("oai::42"))
        } finally {
            h.server.shutdown()
            h.db.close()
        }
    }
    }
}
