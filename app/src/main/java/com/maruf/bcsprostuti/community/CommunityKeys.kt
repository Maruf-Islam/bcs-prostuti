package com.maruf.bcsprostuti.community

import java.security.MessageDigest
import java.text.Normalizer

/**
 * Duplicate fingerprints (pure, shared with the server — see scripts/community/supabase.sql):
 *  - a note = SHA-256 of its HTML with all ASCII whitespace removed, so the same file saved with other line breaks or
 *    indentation is still "the same file"; the server's insert trigger computes exactly this as the primary key.
 *  - a quote = its text in NFC, lower case, without spaces, quote marks and punctuation (“Knowledge is power.” ==
 *    "knowledge is power"); the server's primary key, so a second copy is refused.
 */
object CommunityKeys {
    private val WS = Regex("[ \\t\\n\\r\\u000C\\u000B]+")
    private val QUOTE_JUNK = Regex("[\\s\\p{Punct}“”‘’«»„‚‹›।॥…–—―•·]+")

    fun noteKey(html: String): String = sha256(html.replace(WS, "").toByteArray(Charsets.UTF_8))

    fun noteKey(bytes: ByteArray): String = noteKey(String(bytes, Charsets.UTF_8))

    fun quoteKey(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC).lowercase().replace(QUOTE_JUNK, "")

    /**
     * An imported MCQ = SHA-256 of its question text + its option set, each without case/spaces/punctuation/<u> tags
     * (Srs.normKey), options sorted — so the same MCQ with options in another order is still one question, while two
     * different MCQs with the same stem ("Which one is correct?") stay apart.
     */
    fun questionKey(question: String, options: List<String>): String {
        val n = com.maruf.bcsprostuti.mistakes.Srs::normKey
        return sha256((listOf(n(question)) + options.map(n).sorted()).joinToString("\u0001").toByteArray(Charsets.UTF_8))
    }

    /** Local ids of things that came from the community library. */
    fun noteId(sha: String) = "c-" + sha.take(12)
    fun quoteId(norm: String) = "cq-" + sha256(norm.toByteArray(Charsets.UTF_8)).take(12)

    fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
