package com.maruf.bcsprostuti.content

import java.text.Normalizer

/**
 * Imported question JSON (Settings → ইমপোর্ট) auto-sorted into the bank (pure):
 *  - [subject]: a variant subject name ("English", "Eng", "ইংরেজি", "Math", "গণিত", "ICT", "GK" …) → one of the 10 exact
 *    BCS subject names from config.json;
 *  - [topic]: a blank / generic topic ("", "General", "বিবিধ" …) → the bank topic whose keywords appear in the question
 *    or its options (idiom, preposition, voice, narration, সন্ধি, সমাস, বাগধারা, সংবিধান, মুক্তিযুদ্ধ …), else "অন্যান্য".
 */
object QuestionSorter {
    const val OTHER = "অন্যান্য"

    private fun key(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFC).lowercase().replace(Regex("[\\s\\p{Punct}‘’“”।–—]+"), " ").trim()

    /** alias (normalised) → subject id. Exact matches first; then [PREFIXES] (longest first, so বাংলাদেশ beats বাংলা). */
    private val ALIASES: Map<String, String> = buildMap {
        fun add(id: String, vararg names: String) = names.forEach { put(key(it), id) }
        add("bangla", "bangla", "bengali", "bn", "ban", "bangla language", "bangla literature", "bangla grammar", "বাংলা", "বাংলা ভাষা",
            "বাংলা সাহিত্য", "বাংলা ব্যাকরণ", "বাংলা ভাষা ও সাহিত্য")
        add("english", "english", "eng", "en", "engl", "english language", "english literature", "english grammar", "ইংরেজি", "ইংরেজী",
            "english language literature")
        add("bangladesh", "bangladesh", "bangladesh affairs", "bd affairs", "bd", "bangladesh studies", "বাংলাদেশ", "বাংলাদেশ বিষয়াবলি",
            "বাংলাদেশ বিষয়াবলী", "বাংলাদেশ বিষয়ক")
        add("international", "international", "international affairs", "ia", "world affairs", "international relations", "আন্তর্জাতিক",
            "আন্তর্জাতিক বিষয়াবলি", "আন্তর্জাতিক বিষয়াবলী")
        add("geography", "geography", "geo", "environment", "disaster management", "ভূগোল", "পরিবেশ", "দুর্যোগ ব্যবস্থাপনা",
            "ভূগোল পরিবেশ ও দুর্যোগ ব্যবস্থাপনা")
        add("science", "science", "general science", "gs", "sci", "বিজ্ঞান", "সাধারণ বিজ্ঞান")
        add("ict", "ict", "computer", "computer science", "it", "information technology", "কম্পিউটার", "তথ্যপ্রযুক্তি", "আইসিটি",
            "কম্পিউটার ও তথ্যপ্রযুক্তি")
        add("math", "math", "maths", "mathematics", "arithmetic", "mathematical reasoning", "গণিত", "গাণিতিক যুক্তি", "পাটিগণিত", "বীজগণিত", "জ্যামিতি")
        add("mental", "mental", "mental ability", "mental skills", "reasoning", "iq", "analytical ability", "মানসিক দক্ষতা", "মানসিক")
        add("ethics", "ethics", "ethics values and good governance", "good governance", "values", "নৈতিকতা", "মূল্যবোধ", "সুশাসন",
            "নৈতিকতা মূল্যবোধ ও সুশাসন")
    }
    private val GK = setOf("gk", "general knowledge", "সাধারণ জ্ঞান", "general awareness")
    private val PREFIXES = ALIASES.entries.filter { it.key.length >= 3 }.sortedByDescending { it.key.length }

    /**
     * Exact subject name for [raw] (the question text decides "GK": Bangladesh or International); [raw] unchanged when
     * nothing matches. [subjectIdByName]: config's exact name → id.
     */
    fun subject(raw: String, question: String, subjectIdByName: Map<String, String>): String {
        if (subjectIdByName.isEmpty() || raw in subjectIdByName) return raw
        val nameById = subjectIdByName.entries.associate { (n, id) -> id to n }
        val k = key(raw)
        nameById[k]?.let { return it } // a subject id ("bangladesh")
        subjectIdByName.keys.firstOrNull { key(it) == k }?.let { return it }
        if (k in GK) return nameById[if (Regex("বাংলাদেশ|bangladesh", RegexOption.IGNORE_CASE).containsMatchIn(question)) "bangladesh" else "international"] ?: raw
        val id = ALIASES[k] ?: PREFIXES.firstOrNull { k.startsWith(it.key + " ") || k.startsWith(it.key) && it.key.length >= 4 }?.value
        return id?.let { nameById[it] } ?: raw
    }

    private val GENERIC = setOf("", "general", "misc", "miscellaneous", "others", "other", "mixed", "mcq", "question", "questions", "gk",
        "অন্যান্য", "বিবিধ", "সাধারণ", "মিশ্র", "প্রশ্ন")

    fun isGeneric(topic: String, subjectName: String): Boolean = key(topic).let { it in GENERIC || it == key(subjectName) }

    /** subject id → (keywords, topic). First match wins, so specific rules come first. Topics are the bank's own names. */
    private val RULES: Map<String, List<Pair<List<String>, String>>> = mapOf(
        "english" to listOf(
            listOf("idiom", "phrase") to "Idioms & Phrases",
            listOf("preposition") to "Appropriate Prepositions",
            listOf("group verb", "phrasal verb") to "Group Verbs",
            listOf("voice", "passive", "active form") to "Voice Change",
            listOf("narration", "indirect speech", "direct speech", "reported speech") to "Narration",
            listOf("spelling", "correctly spelt", "correctly spelled") to "Correct Spelling",
            listOf("one word", "substitut") to "Substitution",
            listOf("synonym", "nearest meaning", "similar meaning") to "Synonym",
            listOf("antonym", "opposite") to "Antonym",
            listOf("translat", "ইংরেজি অনুবাদ", "অনুবাদ") to "Translations",
            listOf("tag question") to "Tag Questions",
            listOf("right form", "correct form of verb") to "Right Form of Verbs",
            listOf("conditional", "if i were") to "Conditional Sentence",
            listOf("proverb") to "Proverbs",
            listOf("parts of speech", "part of speech") to "Interchange of Parts of Speech",
            listOf("article", "determiner") to "Determiners & their usages with Nouns",
            listOf("tense") to "Tense",
            listOf("poem", "poet", "novel", "drama", "play", "written by", "wrote", "author", "literature", "sonnet", "shakespeare") to "English Literature",
            listOf("correct sentence", "incorrect", "error") to "Corrections",
            listOf("meaning") to "Vocabulary",
        ),
        "bangla" to listOf(
            listOf("সন্ধি") to "সন্ধি",
            listOf("সমাস") to "সমাস",
            listOf("বাগধারা", "প্রবাদ") to "বাগধারা",
            listOf("সমার্থক", "প্রতিশব্দ") to "সমার্থক শব্দ",
            listOf("বিপরীত") to "বিপরীতার্থক শব্দ",
            listOf("পারিভাষিক", "পরিভাষা") to "পারিভাষিক শব্দ",
            listOf("এক কথায়", "এককথায়") to "এককথায় প্রকাশ",
            listOf("বানান") to "বানান শুদ্ধি",
            listOf("শুদ্ধ বাক্য", "অশুদ্ধ বাক্য", "বাক্যশুদ্ধি") to "বাক্যশুদ্ধি",
            listOf("প্রত্যয়") to "প্রত্যয়",
            listOf("উপসর্গ") to "উপসর্গ",
            listOf("কারক", "বিভক্তি") to "কারক",
            listOf("বাচ্য", "উক্তি") to "বাচ্য ও উক্তি",
            listOf("লিঙ্গ") to "লিঙ্গ",
            listOf("বচন") to "বচন",
            listOf("ধ্বনি", "বর্ণ") to "বর্ণ ও ধ্বনি",
            listOf("চর্যাপদ") to "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)",
            listOf("রবীন্দ্রনাথ") to "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর",
            listOf("নজরুল") to "বাংলা সাহিত্য: কাজী নজরুল ইসলাম",
            listOf("ছদ্মনাম", "উপাধি") to "বাংলা সাহিত্য: ছদ্মনাম ও উপাধি",
            listOf("পত্রিকা", "সাময়িক") to "বাংলা সাহিত্য: সাময়িকপত্র",
            listOf("মঙ্গলকাব্য", "বৈষ্ণব", "মধ্যযুগ", "পুঁথি") to "বাংলা সাহিত্য: মধ্যযুগ",
            listOf("উপন্যাস", "কাব্যগ্রন্থ", "নাটক", "রচয়িতা", "রচিত", "গল্পগ্রন্থ", "লেখক", "কবি", "গ্রন্থ") to "বাংলা সাহিত্য: আধুনিক যুগ",
            listOf("অর্থ কী", "শব্দের অর্থ") to "শব্দের অর্থ",
            listOf("পদ") to "পদ প্রকরণ",
        ),
        "bangladesh" to listOf(
            listOf("সংবিধান", "অনুচ্ছেদ", "constitution", "সংশোধনী") to "বাংলাদেশের সংবিধান",
            listOf("মুক্তিযুদ্ধ", "সেক্টর", "১৯৭১", "liberation war", "মুজিবনগর") to "মুক্তিযুদ্ধ",
            listOf("ভাষা আন্দোলন", "১৯৫২", "শহীদ মিনার") to "ভাষা আন্দোলন",
            listOf("জনপদ") to "প্রাচীন জনপদ",
            listOf("নৃগোষ্ঠী", "উপজাতি", "পার্বত্য") to "পার্বত্য চট্টগ্রাম ও নৃগোষ্ঠী",
            listOf("জিডিপি", "gdp", "বাজেট", "অর্থনীতি", "রপ্তানি", "রেমিট্যান্স", "মাথাপিছু") to "বাংলাদেশের অর্থনীতি",
            listOf("গ্যাস", "খনিজ", "কয়লা", "বিদ্যুৎ") to "শক্তি ও খনিজ সম্পদ",
            listOf("কৃষি", "ধান", "ফসল") to "কৃষি",
            listOf("জনসংখ্যা", "আদমশুমারি", "জনশুমারি") to "জনসংখ্যা",
            listOf("নদী", "river", "হাওর", "দ্বীপ") to "ভূপ্রকৃতি ও নদনদী",
            listOf("সেতু", "মেট্রো", "রেল", "বন্দর", "মহাসড়ক") to "যোগাযোগ ও অবকাঠামো",
            listOf("ক্রিকেট", "খেলা", "ফুটবল") to "খেলাধুলা",
        ),
        "international" to listOf(
            listOf("জাতিসংঘ", "united nations", "ন্যাটো", "nato", "সার্ক", "আসিয়ান", "সংস্থা", "organization", "সদর দপ্তর") to "আন্তর্জাতিক সংগঠন",
            listOf("বিশ্বব্যাংক", "world bank", "imf", "wto", "আইএমএফ") to "আন্তর্জাতিক অর্থনৈতিক প্রতিষ্ঠান",
            listOf("চুক্তি", "treaty", "সনদ") to "আন্তর্জাতিক চুক্তি ও সনদ",
            listOf("জলবায়ু", "cop", "কপ", "প্যারিস চুক্তি") to "পরিবেশ ও জলবায়ু কূটনীতি",
            listOf("দিবস") to "আন্তর্জাতিক দিবস",
            listOf("নোবেল", "পুরস্কার", "nobel") to "পুরস্কার ও সম্মাননা",
            listOf("বিশ্বযুদ্ধ", "বিপ্লব", "world war", "যুদ্ধ") to "বিশ্ব ইতিহাস",
            listOf("রাজধানী", "মুদ্রা", "capital", "currency", "পার্লামেন্ট", "আইনসভা") to "দেশ পরিচিতি",
            listOf("অলিম্পিক", "বিশ্বকাপ", "olympic", "world cup") to "খেলাধুলা",
        ),
        "geography" to listOf(
            listOf("দুর্যোগ", "ঘূর্ণিঝড়", "ভূমিকম্প", "বন্যা", "সুনামি", "cyclone", "earthquake") to "দুর্যোগ ব্যবস্থাপনা",
            listOf("অক্ষাংশ", "দ্রাঘিমা", "latitude", "longitude") to "অক্ষাংশ, দ্রাঘিমা ও সময়",
            listOf("বায়ুমণ্ডল", "ওজোন", "স্তর") to "বায়ুমণ্ডল",
            listOf("প্রণালী", "খাল", "strait", "canal") to "প্রণালী ও খাল",
            listOf("সাগর", "মহাসাগর", "ocean") to "সমুদ্র ও মহাসাগর",
            listOf("পর্বত", "মালভূমি", "শৃঙ্গ", "mountain") to "ভূমিরূপ ও পর্বত",
            listOf("দূষণ", "pollution") to "পরিবেশ ও দূষণ",
            listOf("জলবায়ু", "বায়ুপ্রবাহ", "মৌসুমি") to "বায়ুপ্রবাহ ও জলবায়ু",
        ),
        "science" to listOf(
            listOf("উপগ্রহ", "মহাকাশ", "গ্রহ", "satellite") to "মহাকাশ ও প্রযুক্তি",
            listOf("এসিড", "অ্যাসিড", "ক্ষার", "মৌল", "যৌগ", "রাসায়নিক", "ধাতু", "acid", "element") to "রসায়ন",
            listOf("ভিটামিন", "কোষ", "রক্ত", "উদ্ভিদ", "প্রাণী", "রোগ", "হরমোন", "vitamin", "ক্রোমোজোম") to "জীববিজ্ঞান",
            listOf("আলো", "শব্দ", "তাপ", "বল", "চুম্বক", "তড়িৎ", "বিদ্যুৎ", "লেন্স", "light", "force") to "পদার্থবিজ্ঞান",
        ),
        "ict" to listOf(
            listOf("নেটওয়ার্ক", "ইন্টারনেট", "network", "internet", "protocol", "http", "lan", "wan", "wifi", "ব্রাউজার") to "নেটওয়ার্ক ও ইন্টারনেট",
            listOf("operating system", "অপারেটিং", "windows", "linux") to "অপারেটিং সিস্টেম",
            listOf("binary", "বাইনারি", "hexadecimal", "সংখ্যা পদ্ধতি", "octal") to "সংখ্যা পদ্ধতি",
            listOf("virus", "ভাইরাস", "hack", "security", "firewall", "ম্যালওয়্যার") to "কম্পিউটার নিরাপত্তা",
            listOf("database", "ডেটাবেজ", "ডাটাবেজ", "sql") to "ডেটাবেজ",
            listOf("programming", "প্রোগ্রাম", "algorithm", "অ্যালগরিদম", "compiler") to "প্রোগ্রামিং ও অ্যালগরিদম",
            listOf("logic gate", "গেট", "boolean") to "ডিজিটাল লজিক",
            listOf("ram", "rom", "memory", "মেমরি", "cpu", "প্রসেসর", "processor") to "হার্ডওয়্যার ও মেমরি",
        ),
        "math" to listOf(
            listOf("ল.সা.গু", "গ.সা.গু", "লসাগু", "গসাগু") to "ল.সা.গু ও গ.সা.গু",
            listOf("লাভ", "ক্ষতি") to "লাভ-ক্ষতি",
            listOf("সুদ") to "সুদকষা",
            listOf("শতকরা", "%") to "শতকরা",
            listOf("গড়") to "গড়",
            listOf("অনুপাত") to "অনুপাত ও সমানুপাত",
            listOf("লগ", "log") to "লগারিদম",
            listOf("সম্ভাব্যতা") to "সম্ভাব্যতা",
            listOf("ত্রিভুজ", "কোণ") to "ত্রিভুজ ও কোণ",
            listOf("বৃত্ত") to "বৃত্ত",
            listOf("ক্ষেত্রফল") to "ক্ষেত্রফল",
            listOf("সেট") to "সেট",
            listOf("ধারা") to "ধারা",
            listOf("ভগ্নাংশ") to "ভগ্নাংশ",
            listOf("সমীকরণ") to "সমীকরণ",
        ),
        "mental" to listOf(
            listOf("দিকে", "উত্তর দিকে", "দক্ষিণ দিকে", "direction") to "দিক নির্ণয়",
            listOf("ঘড়ি", "clock") to "ঘড়ি",
            listOf("ক্যালেন্ডার", "বার ছিল", "calendar") to "দিন, মাস ও ক্যালেন্ডার",
            listOf("সম্পর্ক", "relation") to "রক্তের সম্পর্ক",
            listOf("কোড", "code") to "কোডিং-ডিকোডিং",
            listOf("ধারা", "series") to "সংখ্যা ধারা",
        ),
        "ethics" to listOf(
            listOf("দুর্নীতি", "corruption") to "দুর্নীতি প্রতিরোধ",
            listOf("সুশাসন", "governance") to "সুশাসন",
            listOf("মূল্যবোধ", "values") to "মূল্যবোধ",
            listOf("নৈতিক", "ethics", "দর্শন") to "নৈতিকতা ও দর্শন",
        ),
    )

    const val UNKNOWN_SUBJECT = "বিবিধ (ইমপোর্ট)"

    /**
     * No subject in the file: the subject whose topic keywords hit the question (then the options) most; an English-only
     * question with no hit → English; digits/operators → গাণিতিক যুক্তি; else [UNKNOWN_SUBJECT] (its own group in the bank).
     */
    fun guessSubject(question: String, options: List<String>, subjectIdByName: Map<String, String>): String {
        if (subjectIdByName.isEmpty()) return UNKNOWN_SUBJECT
        val nameById = subjectIdByName.entries.associate { (n, id) -> id to n }
        for (text in listOf(question, options.joinToString(" ")).map { Normalizer.normalize(it, Normalizer.Form.NFC).lowercase() }) {
            val scores = RULES.mapValues { (_, rules) -> rules.sumOf { (kws, _) -> kws.count { hit(text, it) } } }.filterValues { it > 0 }
            val best = scores.maxByOrNull { it.value }
            if (best != null && scores.count { it.value == best.value } == 1) return nameById[best.key] ?: UNKNOWN_SUBJECT
        }
        val letters = question.filter { it.isLetter() }
        if (letters.isNotEmpty() && letters.count { it in 'a'..'z' || it in 'A'..'Z' } > letters.length * 0.8) return nameById["english"] ?: UNKNOWN_SUBJECT
        if (question.count { it.isDigit() || it in "+-×÷=%/" } >= 3) return nameById["math"] ?: UNKNOWN_SUBJECT
        return UNKNOWN_SUBJECT
    }

    private fun hit(text: String, kw: String): Boolean =
        if (kw.all { it in 'a'..'z' || it == ' ' }) Regex("\\b" + Regex.escape(kw)).containsMatchIn(text) else text.contains(kw)

    /** [topic] unchanged unless it is blank/generic; then the first keyword rule that hits, else [OTHER]. */
    fun topic(topic: String, subjectName: String, question: String, options: List<String>, subjectIdByName: Map<String, String>): String {
        if (!isGeneric(topic, subjectName)) return topic
        val id = subjectIdByName[subjectName] ?: return topic.ifBlank { OTHER }
        // the question's own words decide first; the options only when the question has no keyword
        val rules = RULES[id].orEmpty()
        for (text in listOf(question, options.joinToString(" ")).map { Normalizer.normalize(it, Normalizer.Form.NFC).lowercase() }) {
            rules.firstOrNull { (kws, _) -> kws.any { hit(text, it) } }?.let { return it.second }
        }
        return OTHER
    }
}
