/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Kamus pemetaan kode divisi/fakultas mentah dari RAMA ke nama fakultas & prodi yang enak dibaca manusia.
 */

import java.util.Locale

/**
 * Maps Universitas Malikussaleh study programs (prodiName / prodiCode / setSpecs)
 * into their canonical Faculty names for realtime cascading filters.
 */
object RamaFacultyMapper {

    const val FACULTY_TEKNIK = "Fakultas Teknik"
    const val FACULTY_FEB = "Fakultas Ekonomi dan Bisnis"
    const val FACULTY_HUKUM = "Fakultas Hukum"
    const val FACULTY_PERTANIAN = "Fakultas Pertanian"
    const val FACULTY_KEDOKTERAN = "Fakultas Kedokteran"
    const val FACULTY_FISIP = "Fakultas Ilmu Sosial dan Ilmu Politik"
    const val FACULTY_FKIP = "Fakultas Keguruan dan Ilmu Pendidikan"
    const val FACULTY_OTHER = "Program Lainnya"

    private data class FacultyRule(val faculty: String, val keywords: List<String>)

    private val orderedRules = listOf(
        FacultyRule(
            FACULTY_KEDOKTERAN,
            listOf(
                "kedokteran", "profesi dokter", "psikologi", "keperawatan",
                "kesehatan masyarakat", "farmasi", "kebidanan", "dokter"
            )
        ),
        FacultyRule(
            FACULTY_FKIP,
            listOf(
                "pendidikan", "pend.", "fkip", "pgsd", "bahasa indonesia",
                "matematika pendidikan", "kimia pendidikan", "fisika pendidikan",
                "biologi pendidikan", "vokasional"
            )
        ),
        FacultyRule(
            FACULTY_HUKUM,
            listOf(
                "ilmu hukum", "hukum", "kenotariatan", "magister hukum"
            )
        ),
        FacultyRule(
            FACULTY_FEB,
            listOf(
                "manajemen", "akuntansi", "ekonomi pembangunan", "ekonomi syariah",
                "ilmu ekonomi", "ekonomi dan bisnis", "keuangan", "perbankan",
                "kewirausahaan", "perpajakan", "kesekretariatan", "ekonomi",
                "bisnis", "feb"
            )
        ),
        FacultyRule(
            FACULTY_PERTANIAN,
            listOf(
                "agroteknologi", "agribisnis", "akuakultur", "ilmu kelautan",
                "perikanan", "peternakan", "kehutanan", "teknologi hasil pertanian",
                "ilmu tanah", "proteksi tanaman", "pertanian", "kelautan"
            )
        ),
        FacultyRule(
            FACULTY_FISIP,
            listOf(
                "ilmu politik", "ilmu komunikasi", "administrasi publik",
                "administrasi negara", "administrasi bisnis", "sosiologi",
                "antropologi", "hubungan internasional", "ilmu pemerintahan",
                "ilmu sosial", "fisip", "komunikasi", "politik"
            )
        ),
        FacultyRule(
            FACULTY_TEKNIK,
            listOf(
                "teknik informatika", "sistem informasi", "informatika",
                "teknik sipil", "teknik mesin", "teknik kimia", "teknik elektro",
                "teknik industri", "teknik arsitektur", "arsitektur", "teknik material",
                "teknik logistik", "teknik energi", "energi terbarukan",
                "teknik komputer", "teknik lingkungan", "teknologi informasi",
                "rekayasa", "ilmu komputer", "teknik", "sipil", "mesin", "elektro"
            )
        )
    )

    /**
     * Resolves the canonical faculty name for a RAMA record using its prodiName,
     * prodiCode, and raw/decoded setSpecs.
     */
    fun resolveFaculty(
        prodiName: String?,
        prodiCode: String? = null,
        setSpecs: List<String> = emptyList()
    ): String {
        val candidates = buildList {
            if (!prodiName.isNullOrBlank()) add(prodiName)
            if (!prodiCode.isNullOrBlank()) add(prodiCode)
            setSpecs.forEach { raw ->
                val decoded = SetSpecDecoder.decode(raw)
                if (decoded.isNotBlank()) add(decoded)
            }
        }
        val joined = candidates.joinToString(" ").lowercase(Locale.ROOT)
        if (joined.isBlank()) return FACULTY_OTHER

        for (rule in orderedRules) {
            if (rule.keywords.any { kw -> joined.contains(kw) }) {
                return rule.faculty
            }
        }
        return FACULTY_OTHER
    }

    /**
     * Returns all known faculties present in the given prodi/setSpec entries, sorted
     * consistently in official campus order with "Program Lainnya" last.
     */
    fun sortFaculties(faculties: Iterable<String>): List<String> {
        val officialOrder = orderedRules.map { it.faculty } + FACULTY_OTHER
        return faculties.distinct().sortedWith(
            compareBy<String> { name ->
                val idx = officialOrder.indexOf(name)
                if (idx >= 0) idx else officialOrder.size
            }.thenBy { it }
        )
    }
}
