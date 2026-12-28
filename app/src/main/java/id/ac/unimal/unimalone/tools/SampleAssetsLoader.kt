/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Gudang loader buat 21 file data contoh sintetis dan preset kueri asli di assets/samples/,
 * lengkap dengan state controller biar tombol "Coba Data Contoh" di tiap alat nyambung satu jalur.
 */
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import id.ac.unimal.unimalone.domain.GpaCourseItem
import org.json.JSONArray
import org.json.JSONObject

data class CitationSampleItem(
    val id: String,
    val label: String,
    val docType: CitationDocType,
    val draft: CitationDraft
)

data class BooleanPresetSample(
    val id: String,
    val title: String,
    val topic: String,
    val concept1: String,
    val concept2: String,
    val exclude: String,
    val yearFrom: Int,
    val yearTo: Int,
    val rawQuery: String
)

data class SamplingPresetSample(
    val id: String,
    val label: String,
    val mode: String,
    val populationN: Int,
    val marginErrorPct: Double,
    val confidencePct: Double,
    val proportionP: Double,
    val strata: List<Pair<String, Int>> = emptyList(),
    val p1: Double = 0.0,
    val p2: Double = 0.0,
    val alpha: Double = 0.05,
    val power: Double = 0.80
)

data class PowerScenarioSample(
    val id: String,
    val test: String,
    val effectSize: Double,
    val alpha: Double,
    val power: Double,
    val groups: Int = 2,
    val predictors: Int = 1,
    val note: String = ""
)

data class PowerDemoBundle(
    val scenarios: List<PowerScenarioSample>,
    val rawPValues: List<Double>,
    val propSuccesses: Int,
    val propTotal: Int,
    val propConfidencePct: Double,
    val propNote: String
)

data class QualInterviewSample(
    val id: String,
    val role: String,
    val campusZone: String,
    val transcript: String,
    val suggestedCodes: List<Pair<String, String>>
)

data class QualCodebookSample(
    val code: String,
    val definition: String,
    val inclusionRule: String,
    val example: String,
    val theme: String
)

data class SlrDemoBundle(
    val prismaCounts: PrismaCounts,
    val robAssessments: List<RobStudyRow>,
    val records: List<SlrRecord>,
    val conflictCount: Int
)

data class MixedDemoBundle(
    val design: MixedMethodsDesign,
    val jointDisplay: List<JointDisplayRow>,
    val mmatStudies: List<Pair<String, List<String>>>,
    val instrumentMapping: List<Triple<String, String, String>>
)

data class GpaDemoBundle(
    val courses: List<GpaCourseItem>,
    val checklistStates: Map<String, Boolean>
)

data class WorldBankPreset(val code: String, val country: String, val label: String)

data class LiveQueryPresets(
    val journals: List<String>,
    val worldBank: List<WorldBankPreset>,
    val bpsDomainGuide: String,
    val bpsKeywords: List<String>,
    val whoIndicators: List<String>,
    val dataGoIdQueries: List<String>,
    val rssPresetIds: List<String>
)

/**
 * Coordinates per-tool "Coba Data Contoh" triggers, active synthetic flags, and clear actions
 * so ToolScaffold's overflow menu, SampleDataBanner, AI context, and Export watermark stay in sync.
 */
class SampleModeRegistry {
    val activeSampleFlags = mutableStateMapOf<String, Boolean>()
    private val loadCallbacks = mutableMapOf<String, () -> Unit>()
    private val clearCallbacks = mutableMapOf<String, () -> Unit>()

    fun register(toolId: String, onLoad: () -> Unit, onClear: () -> Unit) {
        loadCallbacks[toolId] = onLoad
        clearCallbacks[toolId] = onClear
    }

    fun unregister(toolId: String) {
        loadCallbacks.remove(toolId)
        clearCallbacks.remove(toolId)
    }

    fun hasHandler(toolId: String): Boolean = loadCallbacks.containsKey(toolId)

    fun isSampleActive(toolId: String): Boolean = activeSampleFlags[toolId] == true

    fun markSample(toolId: String, active: Boolean) {
        activeSampleFlags[toolId] = active
    }

    fun triggerLoad(toolId: String): Boolean {
        val cb = loadCallbacks[toolId] ?: return false
        cb()
        activeSampleFlags[toolId] = true
        return true
    }

    fun triggerClear(toolId: String): Boolean {
        val cb = clearCallbacks[toolId] ?: return false
        cb()
        activeSampleFlags[toolId] = false
        return true
    }
}

val LocalSampleModeRegistry = compositionLocalOf<SampleModeRegistry?> { null }

/**
 * Tracks whether the currently rendered tool is displaying synthetic sample data.
 * Used by PublicationExportDialog to default the "Data Contoh Sintetis" watermark toggle ON.
 */
val LocalIsSampleDataActive = compositionLocalOf { false }

@Composable
fun RegisterSampleHandler(
    toolId: String,
    isSampleActive: Boolean,
    onLoadSample: () -> Unit,
    onClearSample: () -> Unit
) {
    val registry = LocalSampleModeRegistry.current ?: return
    val loadRef = androidx.compose.runtime.remember { arrayOf(onLoadSample) }
    val clearRef = androidx.compose.runtime.remember { arrayOf(onClearSample) }
    loadRef[0] = onLoadSample
    clearRef[0] = onClearSample
    SideEffect {
        registry.markSample(toolId, isSampleActive)
        registry.register(
            toolId = toolId,
            onLoad = { loadRef[0]() },
            onClear = { clearRef[0]() }
        )
    }
    DisposableEffect(registry, toolId) {
        registry.register(
            toolId = toolId,
            onLoad = { loadRef[0]() },
            onClear = { clearRef[0]() }
        )
        onDispose {
            registry.unregister(toolId)
        }
    }
}

object SampleAssetsLoader {

    const val DIR = "samples"

    fun readAsset(context: Context, fileName: String): String =
        context.assets.open("$DIR/$fileName").bufferedReader(Charsets.UTF_8).use { it.readText() }

    fun parseCitations(jsonText: String): List<CitationSampleItem> {
        val arr = JSONObject(jsonText).getJSONArray("items")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val dt = runCatching { CitationDocType.valueOf(o.optString("docType", "JOURNAL")) }
                .getOrDefault(CitationDocType.JOURNAL)
            CitationSampleItem(
                id = o.optString("id"),
                label = o.optString("label"),
                docType = dt,
                draft = CitationDraft(
                    title = o.optString("title"),
                    authors = o.optString("authors"),
                    year = o.optString("year"),
                    container = o.optString("container"),
                    volume = o.optString("volume"),
                    issue = o.optString("issue"),
                    pages = o.optString("pages"),
                    doi = o.optString("doi"),
                    publisher = o.optString("publisher"),
                    url = o.optString("url")
                )
            )
        }
    }

    fun parseBooleanPresets(jsonText: String): List<BooleanPresetSample> {
        val arr = JSONObject(jsonText).getJSONArray("presets")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BooleanPresetSample(
                id = o.optString("id"),
                title = o.optString("title"),
                topic = o.optString("topic"),
                concept1 = o.optString("concept1"),
                concept2 = o.optString("concept2"),
                exclude = o.optString("exclude"),
                yearFrom = o.optInt("yearFrom", 2020),
                yearTo = o.optInt("yearTo", 2026),
                rawQuery = o.optString("rawQuery")
            )
        }
    }

    fun parseSamplingPresets(jsonText: String): List<SamplingPresetSample> {
        val arr = JSONObject(jsonText).getJSONArray("scenarios")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val strataArr = o.optJSONArray("strata") ?: JSONArray()
            val strata = (0 until strataArr.length()).map { j ->
                val s = strataArr.getJSONObject(j)
                s.optString("name") to s.optInt("n")
            }
            SamplingPresetSample(
                id = o.optString("id"),
                label = o.optString("label"),
                mode = o.optString("mode"),
                populationN = o.optInt("populationN", 0),
                marginErrorPct = o.optDouble("marginErrorPct", 5.0),
                confidencePct = o.optDouble("confidencePct", 95.0),
                proportionP = o.optDouble("proportionP", 0.5),
                strata = strata,
                p1 = o.optDouble("p1", 0.45),
                p2 = o.optDouble("p2", 0.65),
                alpha = o.optDouble("alpha", 0.05),
                power = o.optDouble("power", 0.80)
            )
        }
    }

    fun parsePowerDemo(jsonText: String): PowerDemoBundle {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("scenarios")
        val scenarios = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PowerScenarioSample(
                id = o.optString("id"),
                test = o.optString("test"),
                effectSize = o.optDouble("effectSize", 0.5),
                alpha = o.optDouble("alpha", 0.05),
                power = o.optDouble("power", 0.80),
                groups = o.optInt("groups", 2),
                predictors = o.optInt("predictors", 1),
                note = o.optString("note")
            )
        }
        val pArr = root.getJSONArray("rawPValues")
        val pVals = (0 until pArr.length()).map { pArr.getDouble(it) }
        val prop = root.getJSONObject("proportionExample")
        return PowerDemoBundle(
            scenarios = scenarios,
            rawPValues = pVals,
            propSuccesses = prop.optInt("successes", 3),
            propTotal = prop.optInt("total", 20),
            propConfidencePct = prop.optDouble("confidencePct", 95.0),
            propNote = prop.optString("note")
        )
    }

    fun parseQualInterviews(jsonText: String): List<QualInterviewSample> {
        val arr = JSONObject(jsonText).getJSONArray("interviews")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val codesArr = o.optJSONArray("suggestedCodes") ?: JSONArray()
            val codes = (0 until codesArr.length()).map { j ->
                val c = codesArr.getJSONObject(j)
                c.optString("code") to c.optString("excerpt")
            }
            QualInterviewSample(
                id = o.optString("id"),
                role = o.optString("role"),
                campusZone = o.optString("campusZone"),
                transcript = o.optString("transcript"),
                suggestedCodes = codes
            )
        }
    }

    fun parseQualCodebook(jsonText: String): List<QualCodebookSample> {
        val arr = JSONObject(jsonText).getJSONArray("entries")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            QualCodebookSample(
                code = o.optString("code"),
                definition = o.optString("definition"),
                inclusionRule = o.optString("inclusionRule"),
                example = o.optString("example"),
                theme = o.optString("theme")
            )
        }
    }

    fun parseQualSaturationCsv(csvText: String): List<Int> {
        return csvText.lineSequence()
            .drop(1)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { it.split(',').getOrNull(1)?.trim()?.toIntOrNull() }
            .toList()
    }

    fun parseQualCodersCsv(csvText: String): List<List<String>> {
        return csvText.lineSequence()
            .drop(1)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line -> line.split(',').drop(1).map { it.trim() } }
            .filter { it.size >= 2 }
            .toList()
    }

    fun parseQualFramework(jsonText: String): Pair<List<String>, List<Pair<String, List<String>>>> {
        val root = JSONObject(jsonText)
        val colsArr = root.getJSONArray("columns")
        val cols = (0 until colsArr.length()).map { colsArr.getString(it) }
        val rowsArr = root.getJSONArray("rows")
        val rows = (0 until rowsArr.length()).map { i ->
            val r = rowsArr.getJSONObject(i)
            val cArr = r.getJSONArray("cells")
            r.optString("caseId") to (0 until cArr.length()).map { cArr.getString(it) }
        }
        return cols to rows
    }

    fun parseSlrDemo(jsonText: String): SlrDemoBundle {
        val root = JSONObject(jsonText)
        val p = root.getJSONObject("prismaCounts")
        val counts = PrismaCounts(
            identifiedDb = p.getInt("identifiedDb"),
            identifiedOther = p.getInt("identifiedOther"),
            duplicatesRemoved = p.getInt("duplicatesRemoved"),
            screened = p.getInt("screened"),
            excludedScreening = p.getInt("excludedScreening"),
            soughtRetrieval = p.getInt("soughtRetrieval"),
            notRetrieved = p.getInt("notRetrieved"),
            assessedEligibility = p.getInt("assessedEligibility"),
            excludedFullText = p.getInt("excludedFullText"),
            includedStudies = p.getInt("includedStudies")
        )
        val robArr = root.getJSONArray("robAssessments")
        val robRows = (0 until robArr.length()).map { i ->
            val r = robArr.getJSONObject(i)
            val jArr = r.getJSONArray("domainJudgments")
            val judgments = (0 until jArr.length()).map { j ->
                runCatching { RobJudgment.valueOf(jArr.getString(j)) }.getOrDefault(RobJudgment.NO_INFO)
            }
            RobStudyRow(r.getString("studyLabel"), judgments)
        }
        val recArr = root.getJSONArray("records")
        var conflicts = 0
        val records = (0 until recArr.length()).map { i ->
            val r = recArr.getJSONObject(i)
            if (r.optBoolean("reviewerConflict", false)) conflicts++
            val dec = runCatching { ScreeningDecision.valueOf(r.optString("decision", "PENDING")) }
                .getOrDefault(ScreeningDecision.PENDING)
            SlrRecord(
                id = r.getString("id"),
                title = r.getString("title"),
                authors = r.optString("authors"),
                year = r.optString("year"),
                abstractText = r.optString("abstractText"),
                doi = r.optString("doi"),
                decision = dec,
                exclusionReason = r.optString("exclusionReason")
            )
        }
        return SlrDemoBundle(counts, robRows, records, conflicts)
    }

    fun parseMixedDemo(jsonText: String): MixedDemoBundle {
        val root = JSONObject(jsonText)
        val design = runCatching { MixedMethodsDesign.valueOf(root.optString("design", "EXPLANATORY_SEQ")) }
            .getOrDefault(MixedMethodsDesign.EXPLANATORY_SEQ)
        val jdArr = root.getJSONArray("jointDisplay")
        val jd = (0 until jdArr.length()).map { i ->
            val o = jdArr.getJSONObject(i)
            JointDisplayRow(
                construct = o.getString("construct"),
                quantFinding = o.getString("quantFinding"),
                qualQuote = o.getString("qualQuote"),
                metaInference = o.getString("metaInference"),
                status = o.optString("status", "Konvergen")
            )
        }
        val mmatArr = root.getJSONArray("mmatStudies")
        val mmat = (0 until mmatArr.length()).map { i ->
            val o = mmatArr.getJSONObject(i)
            val cArr = o.getJSONArray("criteria")
            o.getString("studyId") to (0 until cArr.length()).map { cArr.getString(it) }
        }
        val mapArr = root.getJSONArray("instrumentMapping")
        val mapping = (0 until mapArr.length()).map { i ->
            val o = mapArr.getJSONObject(i)
            Triple(o.getString("item"), o.getString("construct"), o.getString("interviewPrompt"))
        }
        return MixedDemoBundle(design, jd, mmat, mapping)
    }

    fun parseGpaDemo(jsonText: String): GpaDemoBundle {
        val root = JSONObject(jsonText)
        val cArr = root.getJSONArray("courses")
        val courses = (0 until cArr.length()).map { idx ->
            val o = cArr.getJSONObject(idx)
            GpaCourseItem(
                id = "sample_gpa_${idx + 1}",
                courseCode = o.optString("code"),
                courseName = "[Contoh] ${o.optString("name")}",
                credits = o.optInt("credits", 3),
                letterGrade = o.optString("grade", "B"),
                semester = "Semester ${o.optInt("semester", 1)}"
            )
        }
        val chkArr = root.optJSONArray("skripsiChecklist") ?: JSONArray()
        val chkMap = mutableMapOf<String, Boolean>()
        for (i in 0 until chkArr.length()) {
            val o = chkArr.getJSONObject(i)
            chkMap[o.getString("id")] = o.optBoolean("checked", false)
        }
        return GpaDemoBundle(courses, chkMap)
    }

    fun parseLiveQueryPresets(jsonText: String): LiveQueryPresets {
        val root = JSONObject(jsonText)
        val jArr = root.getJSONArray("journals")
        val wbArr = root.getJSONArray("worldBank")
        val bpsObj = root.getJSONObject("bps")
        val bpsKwArr = bpsObj.getJSONArray("keywords")
        val whoArr = root.getJSONArray("whoIndicators")
        val dgArr = root.getJSONArray("dataGoIdQueries")
        val rssArr = root.getJSONArray("rssPresetIds")
        return LiveQueryPresets(
            journals = (0 until jArr.length()).map { jArr.getString(it) },
            worldBank = (0 until wbArr.length()).map { i ->
                val o = wbArr.getJSONObject(i)
                WorldBankPreset(o.getString("code"), o.getString("country"), o.getString("label"))
            },
            bpsDomainGuide = bpsObj.optString("domainGuide"),
            bpsKeywords = (0 until bpsKwArr.length()).map { bpsKwArr.getString(it) },
            whoIndicators = (0 until whoArr.length()).map { whoArr.getString(it) },
            dataGoIdQueries = (0 until dgArr.length()).map { dgArr.getString(it) },
            rssPresetIds = (0 until rssArr.length()).map { rssArr.getString(it) }
        )
    }
}
