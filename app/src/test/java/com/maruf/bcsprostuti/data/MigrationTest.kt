package com.maruf.bcsprostuti.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real migration test: rows written at an old version must survive every migration (CLAUDE.md, "Schema changes"). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class MigrationTest {
    private val name = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun v1ToV2KeepsProgressAndContent() {
        helper.createDatabase(name, 1).use { db ->
            db.execSQL("INSERT INTO vocab_word (id, listId, sortOrder, word, meaningBn, synonyms, antonyms, sample) VALUES ('v-abate','ws',1,'Abate','কমানো','[]','[]',0)")
            db.execSQL("INSERT INTO task (type, trackKey, ref, items, title, subtitle, mandatory, status, createdDay, carriedDays, sortOrder) VALUES ('VOCAB','vocab','','[]','শব্দ','',1,'OPEN',20000,0,0)")
            db.execSQL("INSERT INTO mistake (id, subject, topic, question, options, answer, myAnswer, explanation, source, answerSource, addedAt, streak, reviews, wrongCount, normKey) VALUES ('m1','English','Vocab','Q?','[\"a\",\"b\"]','a','b','','','','2026-12-01',0,0,1,'q')")
            db.execSQL("INSERT INTO kv (`key`, value) VALUES ('corrections', '{}')")
        }
        helper.runMigrationsAndValidate(name, 2, true, *Migrations.ALL).use { db ->
            db.query("SELECT word, definition, source FROM vocab_word").use { c ->
                c.moveToFirst(); assertEquals("Abate", c.getString(0)); assertEquals("", c.getString(1)); assertEquals("", c.getString(2))
            }
            db.query("SELECT COUNT(*) FROM task").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
            db.query("SELECT COUNT(*) FROM mistake").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
            db.query("SELECT COUNT(*) FROM kv").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
            db.execSQL("INSERT INTO entry (kind, term, answer, note, day, weekStart, createdAt) VALUES ('bn_antonym','সৌম্য','উগ্র','',20000,19999,0)")
            db.query("SELECT term, answer FROM entry").use { c -> c.moveToFirst(); assertEquals("উগ্র", c.getString(1)) }
        }
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(name)
    }

    @Test
    fun v2ToV3AddsWordSmartFields() {
        helper.createDatabase(name, 2).use { db ->
            db.execSQL("INSERT INTO vocab_word (id, listId, sortOrder, word, meaningBn, synonyms, antonyms, sample, definition, example, pronunciation, source) VALUES ('ws-abate','wordsmart',1,'Abate','কমানো','[\"subside\"]','[]',0,'to reduce','','uh-BAYT','Word Smart I')")
            db.execSQL("INSERT INTO entry (kind, term, answer, note, day, weekStart, createdAt) VALUES ('prep','Abide by','মেনে চলা','',20000,19999,0)")
            db.execSQL("INSERT INTO kv (`key`, value) VALUES ('edits.vocab', '{}')")
        }
        helper.runMigrationsAndValidate(name, 3, true, *Migrations.ALL).use { db ->
            db.query("SELECT word, synonyms, pos, notes, examples, detail FROM vocab_word").use { c ->
                c.moveToFirst()
                assertEquals("Abate", c.getString(0)); assertEquals("[\"subside\"]", c.getString(1))
                assertEquals("", c.getString(2)); assertEquals("[]", c.getString(3)); assertEquals("[]", c.getString(4)); assertEquals("[]", c.getString(5))
            }
            db.query("SELECT COUNT(*) FROM entry").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
            db.query("SELECT COUNT(*) FROM kv").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        }
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(name)
    }
}
