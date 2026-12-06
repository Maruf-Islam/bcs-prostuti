package com.maruf.bcsprostuti.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleQuestionsTest {
    private val names = mapOf(
        "বাংলা ভাষা ও সাহিত্য" to "bangla", "English Language & Literature" to "english", "বাংলাদেশ বিষয়াবলি" to "bangladesh",
        "আন্তর্জাতিক বিষয়াবলি" to "international", "ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা" to "geography", "সাধারণ বিজ্ঞান" to "science",
        "কম্পিউটার ও তথ্যপ্রযুক্তি" to "ict", "গাণিতিক যুক্তি" to "math", "মানসিক দক্ষতা" to "mental", "নৈতিকতা, মূল্যবোধ ও সুশাসন" to "ethics",
    )

    private fun parse(text: String) = ContentParser.parse("my-questions.json", text, names) as ParsedFile.Questions

    @Test
    fun bareArrayWithLettersYearsAndNoSubject() {
        val r = parse(
            """[
              {"question":"'মহানবী' কোন সমাস?","options":["কর্মধারয়","তৎপুরুষ","বহুব্রীহি","দ্বিগু"],"answer":"কর্মধারয়",
               "exam":"44th BCS","year":"2022","explanation":"মহান যে নবী।","subject":"Bangla"},
              {"q":"Synonym of 'abate' is","choices":{"A":"reduce","B":"rise","C":"fly","D":"run"},"correct":"A","exam":"পেট্রোবাংলা","year":2019},
              {"question":"সংবিধানের কোন অনুচ্ছেদে মৌলিক অধিকার?","options":["২৬","৭","১১","৩৯"],"answer":2,"exam":"BCIC সহকারী কর্মকর্তা"},
              {"question":"x","options":["only one"],"answer":"only one"}
            ]""",
        )
        assertEquals(3, r.items.size)
        val (a, b, c) = r.items
        assertEquals("বাংলা ভাষা ও সাহিত্য", a.subject)
        assertEquals("সমাস", a.topic)
        assertEquals("৪৪তম বিসিএস ২০২২", a.source)
        assertEquals(44, a.bcs)
        assertEquals("মহান যে নবী।", a.explanation)
        assertTrue(a.id.startsWith("imp-"))
        assertEquals("English Language & Literature", b.subject) // guessed (English text / synonym keyword)
        assertEquals("Synonym", b.topic)
        assertEquals("reduce", b.answer)
        assertEquals("পেট্রোবাংলা ২০১৯", b.source)
        assertEquals("বাংলাদেশ বিষয়াবলি", c.subject)
        assertEquals("বাংলাদেশের সংবিধান", c.topic)
        assertEquals("৭", c.answer) // number = 1-based
        assertEquals("high", c.confidence)
        assertEquals(1, r.problems.size) // the one-option item
    }

    @Test
    fun wrappedObjectDuplicatesAndUnmatchedAnswers() {
        val r = parse(
            """{"questions":[
              {"question":"Capital of Japan?","options":["Tokyo","Kyoto","Osaka","Nara"],"answer":"B) Kyoto","exam":"৩৮তম বিসিএস"},
              {"question":"Capital  of Japan ?","options":["Tokyo","Kyoto","Osaka","Nara"],"answer":"Kyoto","exam":"বিসিআইসি ২০২০"},
              {"question":"Largest ocean?","options":["Pacific","Atlantic"],"answer":"Indian","exam":"x"}
            ]}""",
        )
        assertEquals(2, r.items.size)
        assertEquals("৩৮তম বিসিএস · বিসিআইসি ২০২০", r.items[0].source)
        assertEquals("Kyoto", r.items[0].answer)
        assertEquals("low", r.items[1].confidence)
        assertTrue(r.items[1].explanation.startsWith("সন্দেহ"))
    }

    @Test
    fun answerForms() {
        val opts = listOf("ক-অপশন", "খ-অপশন", "গ-অপশন", "ঘ-অপশন")
        fun res(s: String) = SimpleQuestions.resolveAnswer(kotlinx.serialization.json.JsonPrimitive(s), null, opts)
        assertEquals("খ-অপশন", res("খ"))
        assertEquals("গ-অপশন", res("(গ)"))
        assertEquals("ঘ-অপশন", res("d"))
        assertEquals("ঘ-অপশন", res("4"))
        assertNull(res("কিছু না"))
        assertEquals("ক-অপশন", SimpleQuestions.resolveAnswer(null, kotlinx.serialization.json.JsonPrimitive(0), opts))
    }

    @Test
    fun bcsContentAndMistakeFilesStillParseAsBefore() {
        val mistakes = """[{"question":"q","options":["a","b"],"answer":"a","myAnswer":"b","wrongCount":1,"subject":"s"}]"""
        assertTrue(ContentParser.parse("m.json", mistakes, names) is ParsedFile.Mistakes)
        val content = """{"schema":"bcs-content/1","pack":"p","questions":[{"id":"x","subject":"বাংলাদেশ বিষয়াবলি","topic":"কৃষি","question":"q?","options":["a","b"],"answer":"a"}]}"""
        assertTrue(ContentParser.parse("c.json", content, names) is ParsedFile.Content)
    }
}

class SubjectNamesTest {
    @Test
    fun englishLabelsDoNotChangeStoredBanglaKeys() {
        val cfg = AppConfig.parse(java.io.File(
            java.io.File(System.getProperty("user.dir")!!).let { if (java.io.File(it, "content").exists()) it else it.parentFile!! }, "content/config.json",
        ).readText())
        SubjectNames.set(cfg)
        assertEquals("Bangladesh Affairs", SubjectNames.en("বাংলাদেশ বিষয়াবলি"))
        assertEquals("Mathematical Reasoning", SubjectNames.en("math"))
        assertEquals("Something else", SubjectNames.en("Something else"))
        // the stored/matching names stay Bangla
        assertEquals("বাংলাদেশ বিষয়াবলি", cfg.subject("bangladesh")!!.name)
        assertEquals("Bangladesh Affairs", cfg.subject("bangladesh")!!.label)
        assertTrue(cfg.subjects.all { it.nameEn.isNotBlank() })
        assertEquals("BCS", cfg.examBodies.first { it.id == "bcs" }.label)
    }
}
