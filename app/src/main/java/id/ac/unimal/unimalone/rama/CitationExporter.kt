package id.ac.unimal.unimalone.rama

import id.ac.unimal.unimalone.domain.RamaRecord

object CitationExporter {

    fun toRis(records: List<RamaRecord>): String {
        val sb = StringBuilder()
        for (record in records) {
            sb.appendLine("TY  - THES")
            sb.appendLine("TI  - ${cleanLine(record.titleClean)}")
            record.authors.forEach { sb.appendLine("AU  - ${cleanLine(it.display)}") }
            record.advisors.forEach { sb.appendLine("A2  - ${cleanLine(it.display)}") }
            record.publicationYear?.let { sb.appendLine("PY  - $it") }
            record.prodiName?.let { sb.appendLine("PB  - Universitas Malikussaleh ($it)") }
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

            sb.appendLine("@mastersthesis{$key,")
            sb.appendLine("  title = {${escapeBibTex(record.titleClean)}},")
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
        sb.appendLine("oai_identifier,title,authors,advisors,year,level,prodi,status,tier,eprint_url")
        for (record in records) {
            val row = listOf(
                record.oaiIdentifier,
                record.titleClean,
                record.authors.joinToString("; ") { it.display },
                record.advisors.joinToString("; ") { it.display },
                record.publicationYear?.toString().orEmpty(),
                record.qualificationLevel?.name.orEmpty(),
                record.prodiName.orEmpty(),
                record.status.name,
                record.tier.name,
                record.eprintUrl.orEmpty()
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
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
