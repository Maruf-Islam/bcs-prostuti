package com.maruf.bcsprostuti.bank

import com.maruf.bcsprostuti.content.AppConfig
import com.maruf.bcsprostuti.data.QuestionMeta
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class QuestionIndexTest {
    private val root = File(System.getProperty("user.dir")!!).let { if (File(it, "content").exists()) it else it.parentFile!! }
    private val cfg = Json { ignoreUnknownKeys = true }.decodeFromString(AppConfig.serializer(), File(root, "content/config.json").readText())

    @Test
    fun countsAllBanksInOnePassLikeExamFilter() {
        val metas = listOf(
            QuestionMeta("a", "s", "t", "৪৪তম বিসিএস", 44, "high"),
            QuestionMeta("b", "s", "t", "পেট্রোবাংলা: তিতাস ২০২১ · ৩৮তম বিসিএস", null, "high"),
            QuestionMeta("c", "s", "t", "বিসিআইসি ২০১৯", null, "low"),
            QuestionMeta("d", "s", "t", "কোথাও না", null, "high"),
        )
        val entries = QuestionIndex.build(metas, cfg)
        val ids = listOf("all", "bcs", "petrobangla", "bcic", ExamFilter.FIX)
        val counts = QuestionIndex.counts(entries, ids)
        assertEquals(mapOf("all" to 4, "bcs" to 2, "petrobangla" to 1, "bcic" to 1, ExamFilter.FIX to 1), counts)
        // same answers as the old per-row matcher
        for (id in ids) assertEquals(metas.count { ExamFilter.matches(it, id, cfg) }, counts[id])
    }
}
