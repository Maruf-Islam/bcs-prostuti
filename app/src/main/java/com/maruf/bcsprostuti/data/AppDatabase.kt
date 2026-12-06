package com.maruf.bcsprostuti.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

class Converters {
    private val list = ListSerializer(String.serializer())

    @TypeConverter
    fun fromList(value: List<String>): String = Json.encodeToString(list, value)

    @TypeConverter
    fun toList(value: String): List<String> =
        if (value.isBlank()) emptyList() else Json.decodeFromString(list, value)
}

@Database(
    entities = [
        Subject::class, Chapter::class, MemoItem::class, VocabWord::class, Question::class,
        DayPlan::class, TaskEntity::class, TrackState::class, VocabProgress::class,
        ExamAttempt::class, MistakeItem::class, KvEntry::class, EntryItem::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun content(): ContentDao
    abstract fun tasks(): TaskDao
    abstract fun dayPlans(): DayPlanDao
    abstract fun tracks(): TrackDao
    abstract fun kv(): KvDao
    abstract fun vocabProgress(): VocabProgressDao
    abstract fun exams(): ExamDao
    abstract fun mistakes(): MistakeDao
    abstract fun entries(): EntryDao

    companion object {
        /** Bump together with a new entry in [Migrations.ALL] and a migration test. Never use destructive fallback. */
        const val VERSION = 3

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "bcs.db")
                .addMigrations(*Migrations.ALL)
                .build()
    }
}

/**
 * Every schema change adds a Migration here (N-1 -> N). MigrationGuardTest fails the build's
 * unit tests if an exported schema version has no migration path from version 1.
 */
object Migrations {
    /** v2 (weekly routine): Word Smart fields on vocab_word + the user's typed memorizing entries. */
    val M1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            for (col in listOf("definition", "example", "pronunciation", "source")) {
                db.execSQL("ALTER TABLE `vocab_word` ADD COLUMN `$col` TEXT NOT NULL DEFAULT ''")
            }
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `entry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `kind` TEXT NOT NULL, " +
                    "`term` TEXT NOT NULL, `answer` TEXT NOT NULL, `note` TEXT NOT NULL, `day` INTEGER NOT NULL, " +
                    "`weekStart` INTEGER NOT NULL, `taskId` INTEGER, `createdAt` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_entry_weekStart` ON `entry` (`weekStart`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_entry_kind` ON `entry` (`kind`)")
        }
    }

    /** v3 (Word Smart hub): part of speech, Word Smart notes, examples and dictionary lines on vocab_word. */
    val M2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `vocab_word` ADD COLUMN `pos` TEXT NOT NULL DEFAULT ''")
            for (col in listOf("notes", "examples", "detail")) {
                db.execSQL("ALTER TABLE `vocab_word` ADD COLUMN `$col` TEXT NOT NULL DEFAULT '[]'")
            }
        }
    }

    val ALL: Array<Migration> = arrayOf(M1_2, M2_3)
}
