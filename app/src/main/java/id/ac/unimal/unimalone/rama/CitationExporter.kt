/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Konverter cepat metadata record RAMA jadi format sitasi siap tempel kayak BibTeX atau RIS biar urusan daftar pustaka gak bikin begadang.
 */

import id.ac.unimal.unimalone.domain.RamaRecord

object CitationExporter {

    private val bibAcronymTokenRegex = Regex("\\b([A-Z]{2,}|[A-Z][a-z]*[A-Z][A-Za-z]*|[A-Za-z]+\\d[A-Za-z0-9]*|COVID-19|IoT|iOS|pH)\\b")

    fun formatTitleForCitation(rawTitle: String): String {
        return RamaNormalizer.toAcademicTitleCase(rawTitle)
    }

    fun toRis(records: List<RamaRecord>): String {
        val sb = StringBuilder()
        for (record in records) {
            val formattedTitle = formatTitleForCitation(record.titleClean)
            sb.appendLine("TY  - THES")
            sb.appendLine("TI  - ${cleanLine(formattedTitle)}")
            record.authors.forEach { sb.appendLine("AU  - ${cleanLine(it.display)}") }
            record.advisors.forEach { sb.appendLine("A2  - ${cleanLine(it.display)}") }
            record.publicationYear?.let { sb.appendLine("PY  - $it") }
            val faculty = RamaFacultyMapper.resolveFaculty(record.prodiName, record.prodiCode, record.setSpecs)
            val prodiPart = record.prodiName?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
            val publisher = if (faculty != RamaFacultyMapper.FACULTY_OTHER) {
                "Universitas Malikussaleh, $faculty$prodiPart"
            } else {
                "Universitas Malikussaleh$prodiPart"
            }
            sb.appendLine("PB  - ${cleanLine(publisher)}")
            record.abstractClean?.takeIf { it.isNotBlank() }?.let { sb.appendLine("AB  - ${cleanLine(it)}") }
            record.subjects.forEach { sb.appendLine("KW  - ${cleanLine(it.label)}") }
            record.eprintUrl?.let { sb.appendLine("UR  - ${cleanLine(it)}") }
            sb.appendLine("ID  - ${cleanLine(record.oaiIdentifier)}")
            sb.appendLine("ER  - ")
            sb.appendLine()
        }
        return sb.toString()
    }

    fun toBibTex(records: List<RamaRecord>): String {
        val sb = StringBuilder()
        for ((idx, record) in records.withIndex()) {
            val authorSlug = record.authors.firstOrNull()?.display
                ?.replace(Regex("[^A-Za-z0-9]"), "")
                ?.take(12)
                ?.lowercase()
                ?.ifBlank { "unimal" } ?: "unimal"
            val yearSlug = record.publicationYear?.toString() ?: "nd"
            val key = "${authorSlug}_${yearSlug}_${record.eprintId ?: idx + 1}"
            val formattedTitle = formatTitleForCitation(record.titleClean)
            val bibTitle = protectBibTexAcronyms(escapeBibTex(formattedTitle))

            val entryType = when (record.qualificationLevel?.name) {
                "S3" -> "phdthesis"
                "S2" -> "mastersthesis"
                else -> "mastersthesis"
            }

            sb.appendLine("@$entryType{$key,")
            sb.appendLine("  title = {$bibTitle},")
            if (record.authors.isNotEmpty()) {
                val joined = record.authors.joinToString(" and ") { escapeBibTex(it.display) }
                sb.appendLine("  author = {$joined},")
            }
            record.publicationYear?.let { sb.appendLine("  year = {$it},") }
            sb.appendLine("  school = {Universitas Malikussaleh${record.prodiName?.let { " - ${escapeBibTex(it)}" } ?: ""}},")
            record.eprintUrl?.let { sb.appendLine("  url = {${escapeBibTex(it)}},") }
            record.qualificationName?.let { sb.appendLine("  type = {${escapeBibTex(it)}},") }
            sb.appendLine("  note = {OAI: ${escapeBibTex(record.oaiIdentifier)}}")
            sb.appendLine("}")
            sb.appendLine()
        }
        return sb.toString()
    }

    fun toCsv(records: List<RamaRecord>): String {
        val sb = StringBuilder()
        sb.appendLine("oai_identifier,title,authors,advisors,year,level,faculty,prodi,status,tier,eprint_url")
        for (record in records) {
            val faculty = RamaFacultyMapper.resolveFaculty(record.prodiName, record.prodiCode, record.setSpecs)
            val row = listOf(
                record.oaiIdentifier,
                formatTitleForCitation(record.titleClean),
                record.authors.joinToString("; ") { it.display },
                record.advisors.joinToString("; ") { it.display },
                record.publicationYear?.toString().orEmpty(),
                record.qualificationLevel?.name.orEmpty(),
                faculty,
                record.prodiName.orEmpty(),
                record.status.name,
                record.tier.name,
                record.eprintUrl.orEmpty()
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun protectBibTexAcronyms(escaped: String): String {
        return bibAcronymTokenRegex.replace(escaped) { match ->
            "{${match.value}}"
        }
    }

    private fun cleanLine(text: String): String = text.replace('\n', ' ').replace('\r', ' ').trim()

    private fun escapeBibTex(text: String): String {
        return cleanLine(text)
            .replace("{", "\\{")
            .replace("}", "\\}")
            .replace("&", "\\&")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }

    private fun escapeCsv(text: String): String {
        val cleaned = cleanLine(text)
        // Mitigate spreadsheet formula injection
        val safe = if (cleaned.startsWith("=") || cleaned.startsWith("+") || cleaned.startsWith("-") || cleaned.startsWith("@")) {
            "'$cleaned"
        } else {
            cleaned
        }
        return "\"${safe.replace("\"", "\"\"")}\""
    }
}
