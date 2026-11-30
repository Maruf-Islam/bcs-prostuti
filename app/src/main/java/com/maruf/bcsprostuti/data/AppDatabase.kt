package com.maruf.bcsprostuti.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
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
        ExamAttempt::class, MistakeItem::class, KvEntry::class,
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

    companion object {
        /** Bump together with a new entry in [Migrations.ALL] and a migration test. Never use destructive fallback. */
        const val VERSION = 1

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
    val ALL: Array<Migration> = arrayOf()
}
