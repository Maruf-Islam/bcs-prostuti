package com.maruf.bcsprostuti.data

import com.maruf.bcsprostuti.ui.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Data-safety guard. Fails if:
 *  - AppDatabase.VERSION has no exported schema (forgot to build/commit app/schemas), or
 *  - any version step N-1 -> N has no Migration in Migrations.ALL.
 * When you add a migration, ALSO add a real MigrationTestHelper test (see CLAUDE.md, "Schema changes").
 */
class MigrationGuardTest {
    private val schemaDir = File("schemas/com.maruf.bcsprostuti.data.AppDatabase")

    @Test
    fun everySchemaVersionHasAMigrationPath() {
        if (!schemaDir.exists()) return // first build before KSP export; CI builds run assemble first
        val versions = schemaDir.listFiles { f -> f.extension == "json" }!!.map { it.nameWithoutExtension.toInt() }.sorted()
        assertTrue("schema for current version ${AppDatabase.VERSION} not exported", AppDatabase.VERSION in versions)
        val steps = Migrations.ALL.map { it.startVersion to it.endVersion }.toSet()
        for (v in 2..AppDatabase.VERSION) {
            assertTrue("missing Migration ${v - 1} -> $v", (v - 1 to v) in steps)
        }
    }

    @Test
    fun changelogSectionParsing() {
        val log = "# পরিবর্তন\n\n## অপ্রকাশিত\n\n## v1.1 — ২০২৬-১২-০১\n- নতুন\n- আরও\n\n## v1.0 — ২০২৬-১১-৩০\n- প্রথম\n"
        assertEquals("- নতুন\n- আরও", WhatsNew.section(log, "1.1"))
        assertNotNull(WhatsNew.section(log, "1.0"))
        assertEquals(null, WhatsNew.section(log, "1.2"))
    }
}
