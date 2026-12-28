/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone

/**
 * Ngeuji parser XML OAI-PMH RAMA pakai Robolectric biar resumption token, penulis, dan error protokol kepegang akurat.
 */

import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.RamaStatus
import id.ac.unimal.unimalone.rama.CitationExporter
import id.ac.unimal.unimalone.rama.OaiXmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
class OaiXmlParserRobolectricTest {

    @Test
    fun xmlParser_handlesSyntheticRecordDeletedAndToken() {
        val sampleXml = """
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
                      <dc:creator>Andi Wijaya NIM : 12345678</dc:creator>
                      <uketdterms:advisor>Dr. Rahman</uketdterms:advisor>
                      <uketdterms:department>KODEPRODI21101#S2_Teknik_Energi_Terbarukan</uketdterms:department>
                      <uketdterms:qualificationlevel>S2</uketdterms:qualificationlevel>
                      <dcterms:issued>2026</dcterms:issued>
                      <dcterms:abstract>Abstrak uji sintetis.</dcterms:abstract>
                      <dcterms:isReferencedBy>https://rama.unimal.ac.id/id/eprint/42</dcterms:isReferencedBy>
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

        val result = OaiXmlParser().parseListRecords(ByteArrayInputStream(sampleXml.toByteArray(Charsets.UTF_8)))
        assertTrue(result is id.ac.unimal.unimalone.core.AppResult.Success)
        val page = (result as id.ac.unimal.unimalone.core.AppResult.Success).data
        assertEquals(2, page.records.size)
        val rec = page.records[0]
        assertEquals("oai::42", rec.oaiIdentifier)
        assertEquals(RamaStatus.PUBLISHED, rec.status)
        assertEquals("S2 Teknik Energi Terbarukan", rec.prodiName)
        assertFalse(rec.authors.first().display.contains("12345678"))
        assertEquals(AccessRights.PUBLIC, rec.attachments.first().accessRights)
        assertTrue(page.records[1].isDeleted)
        assertNotNull(page.resumptionToken)
        assertEquals("tok123", page.resumptionToken?.value)

        val ris = CitationExporter.toRis(listOf(rec))
        val bib = CitationExporter.toBibTex(listOf(rec))
        val csv = CitationExporter.toCsv(listOf(rec))
        assertTrue(ris.contains("TY  - THES"))
        assertTrue(bib.contains("@mastersthesis"))
        assertTrue(csv.contains("oai::42"))
    }

    @Test
    fun xmlParser_mapsOaiErrorsInsideHttp200() {
        val noRecordsXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
              <error code="noRecordsMatch">No matching records</error>
            </OAI-PMH>
        """.trimIndent()
        val res = OaiXmlParser().parseListRecords(ByteArrayInputStream(noRecordsXml.toByteArray(Charsets.UTF_8)))
        assertTrue(res is id.ac.unimal.unimalone.core.AppResult.Failure && res.error is id.ac.unimal.unimalone.core.AppError.OaiNoRecordsMatch)

        val badTokenXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
              <error code="badResumptionToken">Expired</error>
            </OAI-PMH>
        """.trimIndent()
        val res2 = OaiXmlParser().parseListRecords(ByteArrayInputStream(badTokenXml.toByteArray(Charsets.UTF_8)))
        assertTrue(res2 is id.ac.unimal.unimalone.core.AppResult.Failure && res2.error is id.ac.unimal.unimalone.core.AppError.OaiBadResumptionToken)
    }

    @Test
    fun xmlParser_filtersOutForbiddenRdfMetadataPrefix() {
        val formatsXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
              <ListMetadataFormats>
                <metadataFormat><metadataPrefix>uketd_dc</metadataPrefix></metadataFormat>
                <metadataFormat><metadataPrefix>oai_dc</metadataPrefix></metadataFormat>
                <metadataFormat><metadataPrefix>rdf</metadataPrefix></metadataFormat>
              </ListMetadataFormats>
            </OAI-PMH>
        """.trimIndent()
        val res = OaiXmlParser().parseMetadataFormats(ByteArrayInputStream(formatsXml.toByteArray(Charsets.UTF_8)))
        assertTrue(res is id.ac.unimal.unimalone.core.AppResult.Success)
        val formats = (res as id.ac.unimal.unimalone.core.AppResult.Success).data
        assertTrue("uketd_dc" in formats)
        assertTrue("oai_dc" in formats)
        assertFalse("rdf" in formats)
    }
}
