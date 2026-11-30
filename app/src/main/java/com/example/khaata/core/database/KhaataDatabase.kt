package com.example.khaata.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AppMetadataEntity::class, ProjectEntity::class, ProjectPhotoEntity::class], version = 2, exportSchema = true)
abstract class KhaataDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
    abstract fun projectDao(): ProjectDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `location` TEXT NOT NULL, `clientName` TEXT NOT NULL, `clientContact` TEXT NOT NULL, `budgetMinor` INTEGER, `contractMinor` INTEGER, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `description` TEXT NOT NULL, `notes` TEXT NOT NULL, `status` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `project_photos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `projectId` INTEGER NOT NULL, `fileName` TEXT NOT NULL, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_photos_projectId` ON `project_photos` (`projectId`)")
            }
        }
        fun create(context: Context): KhaataDatabase = Room.databaseBuilder(
            context.applicationContext,
            KhaataDatabase::class.java,
            "khaata.db",
        ).addMigrations(MIGRATION_1_2).build() // Future schema changes require explicit, tested migrations.
    }
}
