package com.maruf.bcsprostuti.content

import com.maruf.bcsprostuti.settings.Knobs
import com.maruf.bcsprostuti.settings.KnobsResolver
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentTest {
    private val root = File(System.getProperty("user.dir")!!).let { if (File(it, "content").exists()) it else it.parentFile!! }

    @Test
    fun vocabCsvWithQuotesAndListSeparators() {
        val csv = "﻿word,meaning_bn,synonyms,antonyms\r\n" +
            "Abate,\"কমা, হ্রাস পাওয়া\",subside;lessen|decline,intensify\n" +
            "\"Say \"\"hi\"\"\",অভিবাদন,,\n\n"
        val r = ContentParser.parse("vocab/my-words.csv", csv) as ParsedFile.Content
        assertEquals(2, r.vocab.size)
        val a = r.vocab[0]
        assertEquals("Abate", a.word)
        assertEquals("কমা, হ্রাস পাওয়া", a.meaningBn)
        assertEquals(listOf("subside", "lessen", "decline"), a.synonyms)
        assertEquals("my-words", a.listId)
        assertEquals("Say \"hi\"", r.vocab[1].word)
        assertEquals(0, a.sortOrder)
    }

    @Test
    fun banglaTextIsNfcNormalised() {
        // ো written as ে + া (decomposed) must become the single code point U+09CB
        val decomposed = "কো"
        val json = """{"schema":"bcs-content/1","memoItems":[{"id":"x","topic":"bn-samas","item":"$decomposed","answer":"a"}]}"""
        val r = ContentParser.parse("x.json", json) as ParsedFile.Content
        assertEquals("কো", r.memo.single().item)
    }

    @Test
    fun badQuestionsAreSkippedAndReported() {
        val json = """
            {"schema":"bcs-content/1","questions":[
              {"id":"q1","subject":"বাংলা ভাষা ও সাহিত্য","topic":"সমাস","question":"Q?","options":["ক","খ","গ","ঘ"],"answer":"ক"},
              {"id":"q2","subject":"বাংলা ভাষা ও সাহিত্য","topic":"সমাস","question":"Q2?","options":["ক","খ","গ","ঘ"],"answer":"ঙ"},
              {"id":"q1","subject":"x","question":"dup","options":[],"answer":"y"}
            ]}
        """.trimIndent()
        val r = ContentParser.parse("q.json", json) as ParsedFile.Content
        assertEquals(listOf("q1"), r.questions.map { it.id })
        assertEquals(2, r.problems.size)
    }

    @Test
    fun mergedQuestionsAreParsed() {
        val json = """
            {"schema":"bcs-content/1","pack":"merged-questions","mergedQuestions":[
              {"id":"expert-1","into":"bcs26-041","question":"Q?","source":"২৬তম বিসিএস"},
              {"id":"self","into":"self"}, {"id":"","into":"x"}
            ]}
        """.trimIndent()
        val r = ContentParser.parse("merged.json", json) as ParsedFile.Content
        assertEquals(mapOf("expert-1" to "bcs26-041"), r.merged)
        assertTrue(r.questions.isEmpty() && r.problems.isEmpty())
    }

    @Test
    fun everyExamInAMergedSourceCounts() {
        val s = "২৬তম বিসিএস · ২১তম বিসিএস · পেট্রোবাংলা: বাপেক্স সহকারী ব্যবস্থাপক (সাধারণ) ২০২৩"
        assertEquals(setOf(26, 21), com.maruf.bcsprostuti.bank.Sources.bcsNumbers(null, s))
        assertEquals(setOf(26, 44), com.maruf.bcsprostuti.bank.Sources.bcsNumbers(44, "26তম বিসিএস"))
        assertEquals(3, com.maruf.bcsprostuti.bank.Sources.parts(s).size)
        val cfg = AppConfig.parse(File(root, "content/config.json").readText())
        val meta = com.maruf.bcsprostuti.data.QuestionMeta("q", "বাংলা ভাষা ও সাহিত্য", "সমাস", s, 26, "high")
        assertTrue(com.maruf.bcsprostuti.bank.ExamFilter.matches(meta, "bcs", cfg))
        assertTrue(com.maruf.bcsprostuti.bank.ExamFilter.matches(meta, "petrobangla", cfg))
        assertTrue(!com.maruf.bcsprostuti.bank.ExamFilter.matches(meta, "bcic", cfg))
    }

    @Test
    fun chapterSubjectNameMapsToId() {
        val json = """{"schema":"bcs-content/1","chapters":[{"id":"bd-01","subject":"বাংলাদেশ বিষয়াবলি","order":1,"title":"সংবিধান","pageStart":1,"pageEnd":30}]}"""
        val r = ContentParser.parse("c.json", json, mapOf("বাংলাদেশ বিষয়াবলি" to "bangladesh")) as ParsedFile.Content
        assertEquals("bangladesh", r.chapters.single().subjectId)
    }

    @Test
    fun recognisesConfigAndMistakeFormats() {
        assertTrue(ContentParser.parse("config.json", """{"schema":"bcs-config/1"}""") is ParsedFile.Config)
        val mistakes = """[{"id":"a","subject":"s","question":"q","answer":"x","myAnswer":"y","wrongCount":1}]"""
        assertTrue(ContentParser.parse("m.json", mistakes) is ParsedFile.Mistakes)
        assertTrue(ContentParser.parse("r.json", """{"schema":"bcs-routine/1","id":"x","name":"y","weeks":[]}""") is ParsedFile.Routine)
        assertTrue(ContentParser.parse("bad.json", "{oops") is ParsedFile.Unsupported)
    }

    @Test
    fun bundledConfigMatchesMistakeBankAndMarks() {
        val cfg = AppConfig.parse(File(root, "content/config.json").readText())
        val names = listOf(
            "বাংলা ভাষা ও সাহিত্য", "English Language & Literature", "বাংলাদেশ বিষয়াবলি", "আন্তর্জাতিক বিষয়াবলি",
            "ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা", "সাধারণ বিজ্ঞান", "কম্পিউটার ও তথ্যপ্রযুক্তি", "গাণিতিক যুক্তি",
            "মানসিক দক্ষতা", "নৈতিকতা, মূল্যবোধ ও সুশাসন",
        )
        assertEquals(names, cfg.subjects.map { it.name })
        assertEquals(200, cfg.subjects.sumOf { it.marks })
        assertEquals(13, cfg.memoTopics.size)
        val ids = cfg.subjects.map { it.id }.toSet()
        assertTrue(cfg.flexibleSubjects.all { it in ids })
        assertTrue(cfg.bangladeshSubject in ids)
        assertEquals(cfg.memoTopics.size, cfg.memoTopics.map { it.id }.toSet().size)
        assertEquals(cfg.grammarTopics.size, cfg.grammarTopics.map { it.id }.toSet().size)
        // settings block decodes into Knobs without falling back
        val k = KnobsResolver.resolve(cfg.settings, JsonObject(emptyMap()))
        assertEquals("Asia/Dhaka", k.timezone)
        assertEquals(cfg.features.map { it.id }.toSet(), k.features.keys)
    }

    @Test
    fun bundledSampleContentIsValid() {
        val cfg = AppConfig.parse(File(root, "content/config.json").readText())
        val topics = cfg.memoTopics.map { it.id }.toSet()
        File(root, "content").walkTopDown().onEnter { !it.name.startsWith("_") }.filter { it.isFile && (it.extension == "json" || it.extension == "csv") && it.name != "config.json" }
            .forEach { f ->
                when (val r = ContentParser.parse(f.name, f.readText())) {
                    is ParsedFile.Content -> {
                        assertTrue("${f.name}: ${r.problems}", r.problems.isEmpty())
                        assertTrue("${f.name}: unknown memo topic", r.memo.all { it.topicId in topics })
                    }
                    is ParsedFile.Routine -> assertTrue(r.doc.weeks.isNotEmpty())
                    is ParsedFile.Mistakes -> assertTrue("${f.name}: ${r.problems}", r.problems.isEmpty())
                    else -> throw AssertionError("${f.name}: $r")
                }
            }
    }

    @Test
    fun knobsOverridesMergeAndDiff() {
        val defaults = KnobsResolver.json.parseToJsonElement("""{"morningTime":"07:00","features":{"mock":false,"flashcards":false}}""").jsonObject
        val overrides = KnobsResolver.json.parseToJsonElement("""{"morningTime":"06:30","features":{"mock":true}}""").jsonObject
        val k = KnobsResolver.resolve(defaults, overrides)
        assertEquals("06:30", k.morningTime)
        assertEquals(mapOf("mock" to true, "flashcards" to false), k.features)

        val base = Knobs()
        val diff = KnobsResolver.diff(base, base.copy(subjectsPerDay = 3))
        assertEquals(setOf("subjectsPerDay"), diff.keys)
        assertEquals(JsonPrimitive(3), diff["subjectsPerDay"])
    }

    @Test
    fun knobsAreClamped() {
        val k = Knobs(memoItemsPerTask = 50, vocabPerDay = -2).sanitized()
        assertEquals(10, k.memoItemsPerTask)
        assertEquals(0, k.vocabPerDay)
    }

    @Test
    fun textTemplates() {
        val cfg = AppConfig(texts = mapOf("eveningTitle" to "আবশ্যিক {left}টি বাকি"))
        com.maruf.bcsprostuti.core.Bn.latin = false
        assertEquals("আবশ্যিক ২টি বাকি", cfg.text("eveningTitle", "left" to "২"))
        assertTrue(cfg.text("morningTitle", "total" to "৫").contains("৫"))
        com.maruf.bcsprostuti.core.Bn.latin = true
        assertEquals("আবশ্যিক 2টি বাকি", cfg.text("eveningTitle", "left" to "২"))
    }

    private val names = mapOf(
        "বাংলা ভাষা ও সাহিত্য" to "bangla", "English Language & Literature" to "english", "বাংলাদেশ বিষয়াবলি" to "bangladesh",
        "আন্তর্জাতিক বিষয়াবলি" to "international", "ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা" to "geography", "সাধারণ বিজ্ঞান" to "science",
        "কম্পিউটার ও তথ্যপ্রযুক্তি" to "ict", "গাণিতিক যুক্তি" to "math", "মানসিক দক্ষতা" to "mental", "নৈতিকতা, মূল্যবোধ ও সুশাসন" to "ethics",
    )

    @Test
    fun subjectAliasesMapToExactNames() {
        fun s(raw: String, q: String = "") = QuestionSorter.subject(raw, q, names)
        assertEquals("English Language & Literature", s("English"))
        assertEquals("English Language & Literature", s("Eng"))
        assertEquals("English Language & Literature", s("ইংরেজি"))
        assertEquals("English Language & Literature", s("english 2nd paper"))
        assertEquals("বাংলা ভাষা ও সাহিত্য", s("Bangla"))
        assertEquals("বাংলা ভাষা ও সাহিত্য", s("বাংলা"))
        assertEquals("বাংলা ভাষা ও সাহিত্য", s("বাংলা ২য় পত্র"))
        assertEquals("বাংলাদেশ বিষয়াবলি", s("বাংলাদেশ বিষয়াবলী"))
        assertEquals("গাণিতিক যুক্তি", s("Math"))
        assertEquals("গাণিতিক যুক্তি", s("গণিত"))
        assertEquals("কম্পিউটার ও তথ্যপ্রযুক্তি", s("ICT"))
        assertEquals("মানসিক দক্ষতা", s("Mental Ability"))
        assertEquals("সাধারণ বিজ্ঞান", s("science")) // a subject id
        assertEquals("বাংলাদেশ বিষয়াবলি", s("GK", "বাংলাদেশের জাতীয় ফল কোনটি?"))
        assertEquals("আন্তর্জাতিক বিষয়াবলি", s("GK", "জাতিসংঘের সদর দপ্তর কোথায়?"))
        assertEquals("বাংলাদেশ বিষয়াবলি", s("বাংলাদেশ বিষয়াবলি")) // exact stays
        assertEquals("Astrology", s("Astrology")) // unknown stays as typed
    }

    @Test
    fun blankOrGenericTopicsAreKeywordSorted() {
        fun t(topic: String, subject: String, q: String, opts: List<String> = emptyList()) = QuestionSorter.topic(topic, subject, q, opts, names)
        val en = "English Language & Literature"
        val bn = "বাংলা ভাষা ও সাহিত্য"
        assertEquals("Idioms & Phrases", t("", en, "The idiom 'at a stone's throw' means –"))
        assertEquals("Appropriate Prepositions", t("General", en, "Fill in the blank with the right preposition: He is fond ___ music."))
        assertEquals("Voice Change", t("misc", en, "Change the voice: He writes a letter."))
        assertEquals("Narration", t("", en, "Choose the correct indirect speech."))
        assertEquals("সন্ধি", t("", bn, "'বিদ্যালয়' এর সন্ধি বিচ্ছেদ কোনটি?"))
        assertEquals("সমাস", t("বিবিধ", bn, "'মহানবী' কোন সমাস?"))
        assertEquals("বাগধারা", t("অন্যান্য", bn, "'অকাল কুষ্মাণ্ড' বাগধারার অর্থ কী?"))
        assertEquals("বাংলাদেশের সংবিধান", t("", "বাংলাদেশ বিষয়াবলি", "সংবিধানের কোন অনুচ্ছেদে মৌলিক অধিকারের কথা বলা হয়েছে?"))
        assertEquals("মুক্তিযুদ্ধ", t("", "বাংলাদেশ বিষয়াবলি", "মুক্তিযুদ্ধের সময় বাংলাদেশকে কয়টি সেক্টরে ভাগ করা হয়?"))
        assertEquals("কম্পিউটার নিরাপত্তা", t("", "কম্পিউটার ও তথ্যপ্রযুক্তি", "Which one is a computer virus?", listOf("Melissa", "Linux", "RAM", "Java")))
        assertEquals(QuestionSorter.OTHER, t("", "বাংলাদেশ বিষয়াবলি", "কোনটি সঠিক?"))
        assertEquals("সমাস", t("সমাস", bn, "অন্য কিছু")) // a real topic is never touched
        assertEquals("বাগধারা", t("বাংলা ভাষা ও সাহিত্য", bn, "বাগধারা 'ঢাকের কাঠি' অর্থ?")) // topic = subject name is generic
    }

    @Test
    fun importedQuestionJsonIsSortedOnParse() {
        val text = """{"schema":"bcs-content/1","pack":"t","questions":[
            {"id":"x1","subject":"Eng","topic":"","question":"Synonym of 'abate' is –","options":["reduce","rise","fly","run"],"answer":"reduce","source":"t"},
            {"id":"x2","subject":"বাংলা","topic":"General","question":"'হিমালয়' এর সন্ধি বিচ্ছেদ?","options":["হিম+আলয়","হিমা+লয়"],"answer":"হিম+আলয়","source":"t"}]}"""
        val r = ContentParser.parse("questions/t.json", text, names) as ParsedFile.Content
        assertEquals("English Language & Literature", r.questions[0].subject)
        assertEquals("Synonym", r.questions[0].topic)
        assertEquals("বাংলা ভাষা ও সাহিত্য", r.questions[1].subject)
        assertEquals("সন্ধি", r.questions[1].topic)
    }
}
