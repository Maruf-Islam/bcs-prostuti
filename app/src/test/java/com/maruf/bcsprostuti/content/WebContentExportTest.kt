package com.maruf.bcsprostuti.content

import com.maruf.bcsprostuti.data.Chapter
import com.maruf.bcsprostuti.data.MemoItem
import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.data.VocabWord
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Exports the bundled content for the web version (WEB_PLAN.md) with the app's own parser, so the web gets exactly the
 * ids, subjects and topics a phone gets (QuestionSorter, NFC, merged duplicates removed). Runs only when the env var
 * BCS_WEB_OUT names an output folder — used by scripts/web/build_content.sh:
 *   BCS_WEB_OUT=build/web-content ./gradlew testDebugUnitTest --tests '*WebContentExportTest*' --rerun
 * Same file order as ContentImporter.importBundled (alphabetical; a later file's row replaces an earlier one with the same id).
 * Not exported: config.json (bundled into the web app), the routine (web = weekly stack only), mistakes/ (personal data).
 */
class WebContentExportTest {
    private val root = File(System.getProperty("user.dir")!!).let { if (File(it, "content").exists()) it else it.parentFile!! }
    private val json = Json { encodeDefaults = true }

    @Test
    fun exportForWeb() {
        val out = System.getenv("BCS_WEB_OUT")?.takeIf { it.isNotBlank() }
        assumeTrue("BCS_WEB_OUT not set — nothing to export", out != null)
        val dir = File(out!!).let { if (it.isAbsolute) it else File(root, out) }.apply { deleteRecursively(); mkdirs() }

        val cfg = AppConfig.parse(File(root, "content/config.json").readText())
        val subjectIds = cfg.subjects.associate { it.name to it.id }
        val contentDir = File(root, "content")
        val files = contentDir.walkTopDown().onEnter { !it.name.startsWith("_") && !it.name.startsWith(".") }
            .filter { it.isFile && (it.extension == "json" || it.extension == "csv") && it.name != "config.json" }
            .map { it.relativeTo(contentDir).path.replace(File.separatorChar, '/') }
            .filter { !it.startsWith("mistakes/") }
            .sorted().toList()

        val questions = LinkedHashMap<String, Pair<String, Question>>() // id → (group, question)
        val chapters = LinkedHashMap<String, Chapter>()
        val memo = LinkedHashMap<String, MemoItem>()
        val vocab = LinkedHashMap<String, VocabWord>()
        val merged = HashSet<String>()
        for (path in files) {
            val parsed = ContentParser.parse(path, File(contentDir, path).readText(), subjectIds)
            if (parsed !is ParsedFile.Content) continue
            check(parsed.problems.isEmpty()) { "$path: ${parsed.problems.take(3)}" }
            // questions/<group>/… → questions-<group>.json, so a change re-downloads only that group
            val group = path.split('/').let { if (it.first() == "questions" && it.size > 2) it[1] else "other" }
            parsed.questions.forEach { questions[it.id] = group to it }
            parsed.chapters.forEach { chapters[it.id] = it }
            parsed.memo.forEach { memo[it.id] = it }
            if (parsed.replaceVocabList != null) vocab.values.removeAll { it.listId == parsed.replaceVocabList && it.id !in parsed.vocab.map { w -> w.id }.toSet() }
            parsed.vocab.forEach { vocab[it.id] = it }
            merged += parsed.merged.keys
        }
        merged.forEach { questions.remove(it) }

        fun <T> write(name: String, ser: kotlinx.serialization.KSerializer<T>, items: List<T>) =
            File(dir, name).writeText(json.encodeToString(ListSerializer(ser), items))
        questions.values.groupBy({ it.first }, { it.second }).toSortedMap().forEach { (g, qs) -> write("questions-$g.json", Question.serializer(), qs) }
        write("chapters.json", Chapter.serializer(), chapters.values.toList())
        write("memo.json", MemoItem.serializer(), memo.values.toList())
        write("vocab.json", VocabWord.serializer(), vocab.values.toList())
        println("web content: ${questions.size} questions, ${chapters.size} chapters, ${memo.size} memo items, ${vocab.size} words → $dir")
    }
}
