/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Parser streaming XML OAI-PMH lengkap buat handle resumption token, Identify, dan ListRecords RAMA tanpa bikin memori jebol.
 */

import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.MetadataSource
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaSet
import id.ac.unimal.unimalone.domain.Subject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale

data class OaiResumptionToken(
    val value: String,
    val expirationDateUtc: String?,
    val completeListSize: Int?
)

data class OaiListRecordsPage(
    val records: List<RamaRecord>,
    val resumptionToken: OaiResumptionToken?
)

data class OaiIdentifyInfo(
    val repositoryName: String,
    val baseUrl: String,
    val protocolVersion: String,
    val earliestDatestamp: String?,
    val deletedRecord: String?,
    val granularity: String?
)

class OaiXmlParser {

    companion object {
        private const val MAX_DEPTH = 32
        private const val MAX_TEXT_LENGTH = 65_536
        private const val OAI_NS = "http://www.openarchives.org/OAI/2.0/"
        private const val DC_NS = "http://purl.org/dc/elements/1.1/"
        private const val DCTERMS_NS = "http://purl.org/dc/terms/"
    }

    private fun createHardenedParser(input: InputStream): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = true
            isValidating = false
            runCatching { setFeature("http://xmlpull.org/v1/doc/features.html#process-docdecl", false) }
            runCatching { setFeature("http://xmlpull.org/v1/doc/features.html#validation", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        return factory.newPullParser().apply {
            setInput(InputStreamReader(input, Charsets.UTF_8))
        }
    }

    fun parseIdentify(input: InputStream): AppResult<OaiIdentifyInfo> {
        return try {
            val parser = createHardenedParser(input)
            var repoName = ""
            var baseUrl = ""
            var protocol = ""
            var earliest: String? = null
            var deleted: String? = null
            var granularity: String? = null
            var depth = 0
            var currentTag = ""

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        depth++
                        if (depth > MAX_DEPTH) return AppResult.Failure(AppError.XmlParseFailure("Kedalaman XML melebihi batas."))
                        currentTag = parser.name.orEmpty()
                        if (currentTag == "error") {
                            val code = parser.getAttributeValue(null, "code") ?: "unknown"
                            return AppResult.Failure(mapOaiError(code, safeNextText(parser)))
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val txt = parser.text.orEmpty().trim()
                        if (txt.isNotEmpty()) {
                            when (currentTag) {
                                "repositoryName" -> repoName = txt
                                "baseURL" -> baseUrl = txt
                                "protocolVersion" -> protocol = txt
                                "earliestDatestamp" -> earliest = txt
                                "deletedRecord" -> deleted = txt
                                "granularity" -> granularity = txt
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        depth--
                        currentTag = ""
                    }
                }
                event = parser.next()
            }
            AppResult.Success(OaiIdentifyInfo(repoName, baseUrl, protocol, earliest, deleted, granularity))
        } catch (e: Exception) {
            AppResult.Failure(AppError.XmlParseFailure())
        }
    }

    fun parseMetadataFormats(input: InputStream): AppResult<List<String>> {
        return try {
            val parser = createHardenedParser(input)
            val formats = mutableListOf<String>()
            var depth = 0
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        depth++
                        if (depth > MAX_DEPTH) return AppResult.Failure(AppError.XmlParseFailure())
                        val name = parser.name.orEmpty()
                        if (name == "error") {
                            val code = parser.getAttributeValue(null, "code") ?: "unknown"
                            return AppResult.Failure(mapOaiError(code, safeNextText(parser)))
                        }
                        if (name == "metadataPrefix") {
                            val prefix = safeNextText(parser).trim()
                            // Security mandate: rdf prefix is strictly forbidden
                            if (prefix.isNotEmpty() && !prefix.equals("rdf", ignoreCase = true)) {
                                formats.add(prefix)
                            }
                            depth--
                        }
                    }
                    XmlPullParser.END_TAG -> depth--
                }
                event = parser.next()
            }
            AppResult.Success(formats)
        } catch (_: Exception) {
            AppResult.Failure(AppError.XmlParseFailure())
        }
    }

    fun parseListSets(input: InputStream): AppResult<List<RamaSet>> {
        return try {
            val parser = createHardenedParser(input)
            val sets = mutableListOf<RamaSet>()
            var inSet = false
            var spec = ""
            var name = ""
            var depth = 0
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        depth++
                        if (depth > MAX_DEPTH) return AppResult.Failure(AppError.XmlParseFailure())
                        when (parser.name) {
                            "error" -> {
                                val code = parser.getAttributeValue(null, "code") ?: "unknown"
                                return AppResult.Failure(mapOaiError(code, safeNextText(parser)))
                            }
                            "set" -> {
                                inSet = true
                                spec = ""
                                name = ""
                            }
                            "setSpec" -> if (inSet) { spec = safeNextText(parser).trim(); depth-- }
                            "setName" -> if (inSet) { name = safeNextText(parser).trim(); depth-- }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "set" && inSet) {
                            if (spec.isNotEmpty()) {
                                sets.add(
                                    RamaSet(
                                        setSpecRaw = spec,
                                        setSpecDecoded = SetSpecDecoder.decode(spec),
                                        setName = name.ifBlank { SetSpecDecoder.decode(spec) }
                                    )
                                )
                            }
                            inSet = false
                        }
                        depth--
                    }
                }
                event = parser.next()
            }
            AppResult.Success(sets)
        } catch (_: Exception) {
            AppResult.Failure(AppError.XmlParseFailure())
        }
    }

    fun parseListRecords(input: InputStream, metadataSource: MetadataSource = MetadataSource.UKETD_DC): AppResult<OaiListRecordsPage> {
        return try {
            val parser = createHardenedParser(input)
            val records = mutableListOf<RamaRecord>()
            var resumptionToken: OaiResumptionToken? = null
            var depth = 0

            var inRecord = false
            var inHeader = false
            var inMetadata = false

            var oaiId = ""
            var datestamp = ""
            var isDeleted = false
            val setSpecs = mutableListOf<String>()
            val titles = mutableListOf<String>()
            val creators = mutableListOf<String>()
            val advisors = mutableListOf<String>()
            val subjects = mutableListOf<String>()
            val abstracts = mutableListOf<String>()
            val dates = mutableListOf<String>()
            var issuedRaw: String? = null
            var qualificationName: String? = null
            var qualificationLevel: String? = null
            var departmentRaw: String? = null
            var recordType = ""
            var eprintUrl: String? = null
            val identifiers = mutableListOf<String>()
            val accessRightsList = mutableListOf<String>()

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        depth++
                        if (depth > MAX_DEPTH) return AppResult.Failure(AppError.XmlParseFailure("XML terlalu dalam."))
                        val localName = parser.name.orEmpty()
                        val ns = parser.namespace.orEmpty()

                        if (localName == "error" && (ns.isEmpty() || ns == OAI_NS)) {
                            val code = parser.getAttributeValue(null, "code") ?: "unknown"
                            return AppResult.Failure(mapOaiError(code, safeNextText(parser)))
                        }

                        if (localName == "resumptionToken") {
                            val exp = parser.getAttributeValue(null, "expirationDate")
                            val size = parser.getAttributeValue(null, "completeListSize")?.toIntOrNull()
                            val tokenText = safeNextText(parser).trim()
                            if (tokenText.isNotEmpty()) {
                                resumptionToken = OaiResumptionToken(tokenText, exp, size)
                            }
                            depth--
                            event = parser.next()
                            continue
                        }

                        when {
                            localName == "record" -> {
                                inRecord = true
                                inHeader = false
                                inMetadata = false
                                oaiId = ""
                                datestamp = ""
                                isDeleted = false
                                setSpecs.clear()
                                titles.clear()
                                creators.clear()
                                advisors.clear()
                                subjects.clear()
                                abstracts.clear()
                                dates.clear()
                                issuedRaw = null
                                qualificationName = null
                                qualificationLevel = null
                                departmentRaw = null
                                recordType = ""
                                eprintUrl = null
                                identifiers.clear()
                                accessRightsList.clear()
                            }
                            inRecord && localName == "header" -> {
                                inHeader = true
                                isDeleted = parser.getAttributeValue(null, "status")?.equals("deleted", ignoreCase = true) == true
                            }
                            inHeader && localName == "identifier" -> {
                                oaiId = safeNextText(parser).trim()
                                depth--
                            }
                            inHeader && localName == "datestamp" -> {
                                datestamp = safeNextText(parser).trim()
                                depth--
                            }
                            inHeader && localName == "setSpec" -> {
                                val spec = safeNextText(parser).trim()
                                if (spec.isNotEmpty()) setSpecs.add(spec)
                                depth--
                            }
                            inRecord && localName == "metadata" -> inMetadata = true
                            inMetadata -> {
                                val lowerName = localName.lowercase(Locale.ROOT)
                                val isUketd = ns.contains("uketd", ignoreCase = true)
                                val isDc = ns == DC_NS || ns.isEmpty()
                                val isDcTerms = ns == DCTERMS_NS || ns.contains("terms", ignoreCase = true)

                                when {
                                    lowerName == "title" && (isDc || isDcTerms) -> {
                                        safeNextText(parser).takeIf { it.isNotBlank() }?.let(titles::add)
                                        depth--
                                    }
                                    lowerName == "creator" && isDc -> {
                                        safeNextText(parser).takeIf { it.isNotBlank() }?.let(creators::add)
                                        depth--
                                    }
                                    lowerName == "advisor" && (isUketd || isDcTerms || ns.isEmpty()) -> {
                                        safeNextText(parser).takeIf { it.isNotBlank() }?.let(advisors::add)
                                        depth--
                                    }
                                    lowerName == "subject" && isDc -> {
                                        safeNextText(parser).takeIf { it.isNotBlank() }?.let(subjects::add)
                                        depth--
                                    }
                                    (lowerName == "abstract" && isDcTerms) || (lowerName == "description" && isDc) -> {
                                        safeNextText(parser).takeIf { it.isNotBlank() }?.let(abstracts::add)
                                        depth--
                                    }
                                    lowerName == "date" && isDc -> {
                                        safeNextText(parser).takeIf { it.isNotBlank() }?.let(dates::add)
                                        depth--
                                    }
                                    lowerName == "issued" && isDcTerms -> {
                                        issuedRaw = safeNextText(parser).trim().ifBlank { null }
                                        depth--
                                    }
                                    lowerName == "type" && isDc -> {
                                        if (recordType.isBlank()) recordType = safeNextText(parser).trim()
                                        else safeNextText(parser)
                                        depth--
                                    }
                                    lowerName == "qualificationname" -> {
                                        qualificationName = safeNextText(parser).trim().ifBlank { null }
                                        depth--
                                    }
                                    lowerName == "qualificationlevel" -> {
                                        qualificationLevel = safeNextText(parser).trim().ifBlank { null }
                                        depth--
                                    }
                                    lowerName == "department" -> {
                                        departmentRaw = safeNextText(parser).trim().ifBlank { null }
                                        depth--
                                    }
                                    lowerName == "isreferencedby" -> {
                                        val ref = safeNextText(parser).trim()
                                        if (ref.startsWith("http", ignoreCase = true)) eprintUrl = ref
                                        depth--
                                    }
                                    lowerName == "accessrights" -> {
                                        safeNextText(parser).takeIf { it.isNotBlank() }?.let(accessRightsList::add)
                                        depth--
                                    }
                                    lowerName == "identifier" && isDc -> {
                                        val idVal = safeNextText(parser).trim()
                                        if (idVal.isNotEmpty()) identifiers.add(idVal)
                                        depth--
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (parser.name) {
                            "header" -> inHeader = false
                            "metadata" -> inMetadata = false
                            "record" -> {
                                if (inRecord && oaiId.isNotBlank()) {
                                    records.add(
                                        buildRecord(
                                            oaiId = oaiId,
                                            datestamp = datestamp,
                                            isDeleted = isDeleted,
                                            setSpecs = setSpecs.toList(),
                                            titles = titles.toList(),
                                            creators = creators.toList(),
                                            advisors = advisors.toList(),
                                            subjects = subjects.toList(),
                                            abstracts = abstracts.toList(),
                                            dates = dates.toList(),
                                            issuedRaw = issuedRaw,
                                            recordType = recordType,
                                            qualificationName = qualificationName,
                                            qualificationLevelRaw = qualificationLevel,
                                            departmentRaw = departmentRaw,
                                            eprintUrl = eprintUrl,
                                            identifiers = identifiers.toList(),
                                            accessRightsList = accessRightsList.toList(),
                                            source = metadataSource
                                        )
                                    )
                                }
                                inRecord = false
                            }
                        }
                        depth--
                    }
                }
                event = parser.next()
            }

            AppResult.Success(OaiListRecordsPage(records, resumptionToken))
        } catch (_: Exception) {
            AppResult.Failure(AppError.XmlParseFailure())
        }
    }

    private fun buildRecord(
        oaiId: String,
        datestamp: String,
        isDeleted: Boolean,
        setSpecs: List<String>,
        titles: List<String>,
        creators: List<String>,
        advisors: List<String>,
        subjects: List<String>,
        abstracts: List<String>,
        dates: List<String>,
        issuedRaw: String?,
        recordType: String,
        qualificationName: String?,
        qualificationLevelRaw: String?,
        departmentRaw: String?,
        eprintUrl: String?,
        identifiers: List<String>,
        accessRightsList: List<String>,
        source: MetadataSource
    ): RamaRecord {
        val status = SetSpecDecoder.extractStatus(setSpecs)
        val rawTitle = titles.firstOrNull().orEmpty()
        val (cleanTitle, isOcrNoisy) = if (isDeleted) "" to false else RamaNormalizer.normalizeTitle(rawTitle)
        val rawAbstract = abstracts.firstOrNull()
        val cleanAbstract = rawAbstract?.let { RamaNormalizer.normalizeWhitespace(it) }
        val (prodiCode, prodiName) = RamaNormalizer.parseDepartment(departmentRaw)
        val level = if (isDeleted) null else RamaNormalizer.parseQualificationLevel(qualificationLevelRaw, qualificationName)
        val dateRaw = dates.firstOrNull()
        val year = RamaNormalizer.extractYear(dateRaw, issuedRaw, datestamp)

        // Pair attachments strictly by URL identifiers; treat unknown accessRights as RESTRICTED/UNKNOWN
        val attachmentUrls = identifiers.filter {
            val lower = it.lowercase(Locale.ROOT)
            lower.startsWith("http") && (lower.endsWith(".pdf") || lower.endsWith(".docx") || lower.contains("/id/eprint/"))
        }.filterNot { it == eprintUrl }

        val canonicalEprintUrl = eprintUrl ?: identifiers.firstOrNull {
            val lower = it.lowercase(Locale.ROOT)
            lower.startsWith("http") && !lower.endsWith(".pdf") && !lower.endsWith(".docx")
        }

        val attachments = if (isDeleted) emptyList() else attachmentUrls.mapIndexed { idx, url ->
            val fileName = url.substringAfterLast('/').substringBefore('?').ifBlank { "lampiran_${idx + 1}" }
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            // Only assign explicit access right if paired entry exists for this attachment or single universal right applies
            val matchedRightRaw = when {
                accessRightsList.size == attachmentUrls.size -> accessRightsList[idx]
                accessRightsList.size == 1 && attachmentUrls.size == 1 -> accessRightsList[0]
                else -> null
            }
            val rights = RamaNormalizer.parseAccessRights(matchedRightRaw)
            RamaAttachment(
                remoteId = url.substringAfterLast('/'),
                docSlot = RamaNormalizer.extractDocSlot(url),
                url = url,
                fileName = fileName,
                extension = ext,
                category = RamaNormalizer.classifyAttachmentCategory(fileName),
                accessRights = rights
            )
        }

        val subjectObjs = subjects.map { raw ->
            val clean = RamaNormalizer.normalizeWhitespace(raw)
            Subject(code = clean.substringBefore(" "), label = clean)
        }.ifEmpty {
            SetSpecDecoder.extractSubjects(setSpecs).map { Subject(code = it, label = it) }
        }

        return RamaRecord(
            oaiIdentifier = oaiId,
            eprintId = RamaNormalizer.extractEprintId(oaiId, canonicalEprintUrl),
            datestampUtc = datestamp,
            isDeleted = isDeleted,
            status = status,
            recordType = recordType,
            qualificationLevel = level,
            qualificationName = qualificationName?.let { RamaNormalizer.normalizeWhitespace(it) },
            prodiCode = prodiCode,
            prodiName = prodiName,
            titleRaw = rawTitle,
            titleClean = if (isDeleted) "[Deleted Record]" else cleanTitle.ifBlank { oaiId },
            titleIsOcrNoisy = isOcrNoisy,
            abstractRaw = rawAbstract,
            abstractClean = cleanAbstract,
            authors = if (isDeleted) emptyList() else creators.map { RamaNormalizer.normalizePersonName(it) },
            advisors = if (isDeleted) emptyList() else advisors.map { RamaNormalizer.normalizePersonName(it) },
            subjects = if (isDeleted) emptyList() else subjectObjs,
            setSpecs = setSpecs,
            dateRaw = dateRaw,
            issuedRaw = issuedRaw,
            publicationYear = year,
            eprintUrl = canonicalEprintUrl,
            attachments = attachments,
            tier = RamaNormalizer.computeTier(attachments),
            source = source
        )
    }

    private fun safeNextText(parser: XmlPullParser): String {
        val sb = StringBuilder()
        var event = parser.next()
        while (event != XmlPullParser.END_TAG && event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.TEXT || event == XmlPullParser.CDSECT) {
                val chunk = parser.text.orEmpty()
                if (sb.length < MAX_TEXT_LENGTH) {
                    val remaining = MAX_TEXT_LENGTH - sb.length
                    sb.append(chunk.take(remaining))
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun mapOaiError(code: String, message: String): AppError {
        return when (code) {
            "noRecordsMatch" -> AppError.OaiNoRecordsMatch()
            "badResumptionToken" -> AppError.OaiBadResumptionToken()
            "cannotDisseminateFormat" -> AppError.MetadataFormatUnavailable()
            else -> AppError.OaiProtocolError(code, "OAI-PMH error ($code): ${message.take(120)}")
        }
    }
}
