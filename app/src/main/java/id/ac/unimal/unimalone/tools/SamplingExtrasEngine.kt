/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Lanjutan rumus sampel kayak alokasi stratified proporsional, koreksi populasi terbatas, sampai referensi teknik sampling biar Bab III gak ngasal.
 */

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ExtendedSampleFormula(
    val label: String,
    val latexFormula: String,
    val symbols: String,
    val reference: String
) {
    SLOVIN(
        label = "Slovin",
        latexFormula = """n = \frac{N}{1 + N \cdot e^2}""",
        symbols = "n = ukuran sampel; N = populasi; e = batas kesalahan (desimal)",
        reference = "Slovin (1960); dikutip luas dalam metodologi survei umum."
    ),
    YAMANE(
        label = "Yamane",
        latexFormula = """n = \frac{N}{1 + N(e)^2}""",
        symbols = "n = ukuran sampel; N = populasi; e = presisi (mis. 0,05)",
        reference = "Yamane, T. (1967). Statistics: An Introductory Analysis."
    ),
    COCHRAN(
        label = "Cochran",
        latexFormula = """n_0 = \frac{Z^2 \cdot p(1-p)}{e^2}, \quad n = \frac{n_0}{1 + \frac{n_0 - 1}{N}}""",
        symbols = "Z = skor Z tingkat kepercayaan; p = proporsi; e = margin of error; N = populasi (opsional)",
        reference = "Cochran, W. G. (1977). Sampling Techniques."
    ),
    LEMESHOW(
        label = "Lemeshow",
        latexFormula = """n = \frac{Z_{1-\alpha/2}^2 \cdot p(1-p)}{d^2}""",
        symbols = "Z = skor normal standar; p = proporsi maksimum (0,5); d = presisi absolut",
        reference = "Lemeshow, S., et al. (1990). Adequacy of Sample Size in Health Studies."
    ),
    KREJCIE_MORGAN(
        label = "Krejcie–Morgan",
        latexFormula = """n = \frac{\chi^2 \cdot N \cdot p(1-p)}{d^2(N-1) + \chi^2 \cdot p(1-p)}""",
        symbols = "χ² = 3,841 (df=1, α=0,05); N = populasi; p = proporsi; d = margin error",
        reference = "Krejcie, R. V., & Morgan, D. W. (1970). Educational and Psychological Measurement."
    ),
    ISAAC_MICHAEL(
        label = "Isaac & Michael",
        latexFormula = """s = \frac{\lambda^2 \cdot N \cdot P \cdot Q}{d^2(N-1) + \lambda^2 \cdot P \cdot Q}""",
        symbols = "λ² = χ² (1%: 6,635; 5%: 3,841; 10%: 2,706); P=Q=0,5; d = 0,05",
        reference = "Isaac, S., & Michael, W. B. (1981). Handbook in Research and Evaluation."
    ),
    ESTIMASI_MEAN(
        label = "Estimasi Mean",
        latexFormula = """n = \left(\frac{Z_{1-\alpha/2} \cdot \sigma}{E}\right)^2""",
        symbols = "Z = nilai kritis normal; σ = simpangan baku populasi/studi awal; E = batas error mean",
        reference = "Cochran, W. G. (1977); Daniel, W. W. (Biostatistics)."
    ),
    RULE_OF_THUMB_REG(
        label = "Rule of Thumb (Regresi/SEM)",
        latexFormula = """n_{\text{Green}} \geq 50 + 8m, \quad n_{\text{Hair}} \geq 10 \times \text{max}(\text{indikator})""",
        symbols = "m = jumlah prediktor; catatan: rule of thumb bukan pengganti analisis daya (power analysis)",
        reference = "Green, S. B. (1991); Hair, J. F., et al. (PLS-SEM Guidelines)."
    )
}

data class ExtendedFormulaResult(
    val formula: ExtendedSampleFormula,
    val substitutionText: String,
    val rawValue: Double,
    val roundedSample: Int,
    val caveat: String? = null
)

data class StratumAllocation(
    val name: String,
    val populationN: Int,
    val proportionalSample: Int,
    val equalSample: Int
)

data class SamplingTechniqueInfo(
    val name: String,
    val category: String, // Probability | Non-Probability
    val definition: String,
    val whenToUse: String,
    val pros: String,
    val cons: String,
    val example: String
)

object SamplingExtrasEngine {

    val encyclopedia: List<SamplingTechniqueInfo> = listOf(
        SamplingTechniqueInfo("Simple Random Sampling", "Probability", "Setiap anggota populasi memiliki peluang terpilih yang sama secara acak murni.", "Populasi homogen dan kerangka sampel lengkap.", "Minim bias seleksi, mudah dianalisis.", "Sulit bila populasi besar & tersebar geografis.", "Mengundi 100 NIM mahasiswa dari daftar seluruh kampus."),
        SamplingTechniqueInfo("Systematic Sampling", "Probability", "Memilih setiap elemen ke-k (k = N/n) setelah titik awal acak.", "Daftar populasi terurut acak tanpa pola periodik.", "Cepat dan praktis di lapangan.", "Bias jika daftar memiliki pola berulang.", "Wawancara setiap pengunjung ke-5 di perpustakaan."),
        SamplingTechniqueInfo("Stratified Random Sampling", "Probability", "Populasi dibagi menjadi strata homogen lalu diambil acak dari tiap strata.", "Populasi berheterogenitas jelas (prodi, kelas, usia).", "Estimasi presisi tiap subkelompok.", "Membutuhkan data jumlah populasi per strata.", "Sampel mahasiswa proporsional per fakultas."),
        SamplingTechniqueInfo("Cluster Sampling", "Probability", "Unit yang diacak berupa kelompok/klaster geografis atau organisasi.", "Populasi luas dan tidak ada daftar individu lengkap.", "Hemat biaya & waktu lapangan.", "Galat sampling cenderung lebih besar.", "Mengacak 5 desa lalu mensurvei seluruh rumah tangga terpilih."),
        SamplingTechniqueInfo("Multistage Sampling", "Probability", "Pengacakan bertahap (provinsi → kab/kota → kecamatan → responden).", "Survei nasional atau regional skala besar.", "Efisien untuk populasi masif.", "Perhitungan bobot & galat lebih kompleks.", "Survei kemiskinan bertingkat di Aceh."),
        SamplingTechniqueInfo("Purposive Sampling", "Non-Probability", "Pemilihan sampel berdasarkan kriteria spesifik yang ditetapkan peneliti.", "Penelitian kualitatif atau pakar tertentu.", "Data kaya informasi & tepat sasaran.", "Tidak dapat digeneralisasi statistik.", "Mewawancarai dosen pembimbing skripsi berpengalaman."),
        SamplingTechniqueInfo("Quota Sampling", "Non-Probability", "Menetapkan kuota tiap kategori lalu memilih secara non-acak sampai penuh.", "Riset cepat dengan batas waktu/biaya ketat.", "Struktur kelompok mirip populasi.", "Berisiko bias kenyamanan.", "50 responden pria & 50 wanita di pusat perbelanjaan."),
        SamplingTechniqueInfo("Convenience / Accidental", "Non-Probability", "Memilih responden yang kebetulan paling mudah ditemui.", "Studi eksploratif atau uji coba instrumen.", "Cepat dan berbiaya rendah.", "Validitas eksternal lemah.", "Kuesioner mahasiswa di lobi gedung saat jam istirahat."),
        SamplingTechniqueInfo("Snowball Sampling", "Non-Probability", "Responden awal merekomendasikan calon responden berikutnya.", "Populasi tersembunyi atau sulit dijangkau.", "Efektif menemukan jaringan khusus.", "Berisiko homogenitas jaringan.", "Komunitas startup atau informan kunci lokal."),
        SamplingTechniqueInfo("Saturation Sampling", "Non-Probability", "Pengambilan data dilanjutkan hingga tidak muncul tema/informasi baru.", "Riset kualitatif mendalam (grounded/fenomenologi).", "Menjaga kecukupan kedalaman data.", "Ukuran akhir tidak pasti sejak awal.", "Wawancara mendalam sampai tema berulang."),
        SamplingTechniqueInfo("Total Sampling / Sensus", "Non-Probability", "Seluruh anggota populasi dijadikan sampel (biasanya N < 100).", "Populasi kecil dan terjangkau penuh.", "Nol galat sampling.", "Tidak praktis bila N besar.", "Seluruh 45 karyawan pada satu dinas.")
    )

    fun computeExtended(
        formula: ExtendedSampleFormula,
        populationN: Double,
        marginErrorPct: Double,
        confidencePct: Double,
        proportionP: Double,
        sigma: Double,
        predictorsM: Int,
        isaacErrorPct: Int = 5
    ): ExtendedFormulaResult {
        val e = (marginErrorPct / 100.0).coerceIn(0.001, 0.5)
        val alpha = (1.0 - confidencePct / 100.0).coerceIn(0.001, 0.5)
        val z = SampleSizeCalculator.normalQuantile(1.0 - alpha / 2.0)
        val p = proportionP.coerceIn(0.01, 0.99)
        val N = populationN.coerceAtLeast(2.0)

        fun f(v: Double, dec: Int = 3) = String.format(Locale.US, "%.${dec}f", v)

        return when (formula) {
            ExtendedSampleFormula.SLOVIN, ExtendedSampleFormula.YAMANE -> {
                val raw = N / (1.0 + N * e * e)
                val rounded = ceil(raw).toInt()
                ExtendedFormulaResult(
                    formula = formula,
                    substitutionText = "n = ${N.toLong()} / (1 + ${N.toLong()} × ${f(e, 3)}²) = ${N.toLong()} / ${f(1.0 + N * e * e, 3)} = ${f(raw, 2)}",
                    rawValue = raw,
                    roundedSample = rounded
                )
            }
            ExtendedSampleFormula.COCHRAN -> {
                val n0 = (z * z * p * (1.0 - p)) / (e * e)
                val raw = if (populationN >= 2.0) n0 / (1.0 + (n0 - 1.0) / N) else n0
                val rounded = ceil(raw).toInt()
                ExtendedFormulaResult(
                    formula = formula,
                    substitutionText = "n₀ = (${f(z)}² × ${f(p, 2)} × ${f(1 - p, 2)}) / ${f(e, 3)}² = ${f(n0, 2)}" +
                        if (populationN >= 2.0) "\nn (FPC) = ${f(n0, 2)} / (1 + (${f(n0, 2)} − 1)/${N.toLong()}) = ${f(raw, 2)}" else "",
                    rawValue = raw,
                    roundedSample = rounded
                )
            }
            ExtendedSampleFormula.LEMESHOW -> {
                val raw = (z * z * p * (1.0 - p)) / (e * e)
                ExtendedFormulaResult(
                    formula = formula,
                    substitutionText = "n = (${f(z)}² × ${f(p, 2)} × ${f(1 - p, 2)}) / ${f(e, 3)}² = ${f(raw, 2)}",
                    rawValue = raw,
                    roundedSample = ceil(raw).toInt()
                )
            }
            ExtendedSampleFormula.KREJCIE_MORGAN -> {
                val chi = 3.8414588 // chi-square(1, alpha=0.05)
                val raw = (chi * N * p * (1.0 - p)) / (e * e * (N - 1.0) + chi * p * (1.0 - p))
                ExtendedFormulaResult(
                    formula = formula,
                    substitutionText = "n = (3,841 × ${N.toLong()} × ${f(p, 2)} × ${f(1 - p, 2)}) / (${f(e, 3)}²×(${N.toLong()}−1) + 3,841×${f(p * (1 - p), 3)}) = ${f(raw, 2)}",
                    rawValue = raw,
                    roundedSample = ceil(raw).toInt()
                )
            }
            ExtendedSampleFormula.ISAAC_MICHAEL -> {
                val (chi, dErr) = when (isaacErrorPct) {
                    1 -> 6.6349 to 0.05
                    10 -> 2.7055 to 0.05
                    else -> 3.8415 to 0.05
                }
                val raw = (chi * N * 0.25) / (dErr * dErr * (N - 1.0) + chi * 0.25)
                ExtendedFormulaResult(
                    formula = formula,
                    substitutionText = "Taraf kesalahan $isaacErrorPct% (λ² = ${f(chi, 3)}, P=Q=0,5, d=0,05): s = ${f(raw, 2)}",
                    rawValue = raw,
                    roundedSample = ceil(raw).toInt()
                )
            }
            ExtendedSampleFormula.ESTIMASI_MEAN -> {
                val s = sigma.coerceAtLeast(0.01)
                val errAbs = e * s.coerceAtLeast(1.0) // treat marginErrorPct as % or absolute if user sets custom
                val actualE = marginErrorPct.coerceAtLeast(0.01)
                val raw = ((z * s) / actualE).let { it * it }
                ExtendedFormulaResult(
                    formula = formula,
                    substitutionText = "n = ((${f(z)} × ${f(s, 2)}) / ${f(actualE, 2)})² = ${f(raw, 2)} (E diperlakukan sebagai batas error absolut mean)",
                    rawValue = raw,
                    roundedSample = ceil(raw).toInt(),
                    caveat = "Pastikan satuan E sama dengan satuan simpangan baku σ (${f(errAbs, 2)} referensi)."
                )
            }
            ExtendedSampleFormula.RULE_OF_THUMB_REG -> {
                val m = predictorsM.coerceIn(1, 50)
                val green = 50 + 8 * m
                val hair = 10 * m
                val chosen = maxOf(green, hair)
                ExtendedFormulaResult(
                    formula = formula,
                    substitutionText = "Green (1991): 50 + 8($m) = $green\nHair et al. (10× indikator/prediktor): 10 × $m = $hair",
                    rawValue = chosen.toDouble(),
                    roundedSample = chosen,
                    caveat = "Rule of thumb hanya estimasi awal. Untuk publikasi jurnal ketat, tetap jalankan analisis daya (G*Power) pada mode Uji Statistik."
                )
            }
        }
    }

    fun computeStratifiedAllocation(
        strata: List<Pair<String, Int>>,
        totalSample: Int
    ): List<StratumAllocation> {
        val valid = strata.filter { it.first.isNotBlank() && it.second > 0 }
        if (valid.isEmpty() || totalSample <= 0) return emptyList()
        val totalN = valid.sumOf { it.second }.toDouble()
        val equalBase = totalSample / valid.size
        var equalRem = totalSample % valid.size

        val propRaw = valid.map { (name, n) -> name to (n.toDouble() / totalN) * totalSample }
        val propFloor = propRaw.map { it.first to floor(it.second).toInt() }.toMutableList()
        var propRem = totalSample - propFloor.sumOf { it.second }
        val orderByFrac = propRaw.indices.sortedByDescending { propRaw[it].second - propFloor[it].second }
        for (i in orderByFrac) {
            if (propRem <= 0) break
            propFloor[i] = propFloor[i].first to (propFloor[i].second + 1)
            propRem--
        }

        return valid.mapIndexed { idx, (name, n) ->
            val eq = equalBase + if (equalRem-- > 0) 1 else 0
            StratumAllocation(
                name = name,
                populationN = n,
                proportionalSample = propFloor[idx].second.coerceAtMost(n),
                equalSample = eq.coerceAtMost(n)
            )
        }
    }

    /**
     * Deterministic seeded random sample generator (Simple or Systematic interval k = N/n).
     */
    fun generateRandomSampleIds(
        populationN: Int,
        sampleSizeN: Int,
        seed: Long,
        systematic: Boolean
    ): List<Int> {
        val N = populationN.coerceIn(1, 1_000_000)
        val n = sampleSizeN.coerceIn(1, N)
        val rng = Random(seed)
        return if (systematic) {
            val k = N.toDouble() / n.toDouble()
            val start = rng.nextDouble(0.0, k)
            (0 until n).map { i -> ((start + i * k).roundToInt()).coerceIn(1, N) }.distinct().sorted()
        } else {
            val chosen = linkedSetOf<Int>()
            while (chosen.size < n) {
                chosen.add(rng.nextInt(1, N + 1))
            }
            chosen.sorted()
        }
    }
}
