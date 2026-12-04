package com.example.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VocabItemEntity::class,
        GrammarLessonEntity::class,
        RoleplayScenarioEntity::class,
        ExpressionEntity::class,
        SrsCardEntity::class,
        BookEntity::class,
        BookChapterEntity::class,
        SavedAiCreationEntity::class,
        GeoExpandedItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FluentPathRoomDatabase : RoomDatabase() {
    abstract fun curriculumDao(): CurriculumDao

    companion object {
        const val DB_NAME = "fluentpath_curriculum_room.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `geo_expanded_items` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `itemType` TEXT NOT NULL,
                        `formulaOrCategory` TEXT NOT NULL,
                        `summaryEn` TEXT NOT NULL,
                        `summaryAr` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        `sourceApi` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_geo_expanded_items_name` ON `geo_expanded_items` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_geo_expanded_items_itemType` ON `geo_expanded_items` (`itemType`)")
            }
        }

        @Volatile
        private var INSTANCE: FluentPathRoomDatabase? = null

        fun getInstance(context: Context): FluentPathRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FluentPathRoomDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
