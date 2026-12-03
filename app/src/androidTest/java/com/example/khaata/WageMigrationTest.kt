package com.example.khaata

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.khaata.core.database.KhaataDatabase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WageMigrationTest {
    @Test fun upgradesVersionFourWithoutLosingProjects() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "wage-migration-test"
        context.deleteDatabase(name)
        try {
            val assets = InstrumentationRegistry.getInstrumentation().context.assets
            val json = assets.open("com.example.khaata.core.database.KhaataDatabase/4.json").bufferedReader().use { it.readText() }
            val schema = JSONObject(json).getJSONObject("database")
            context.openOrCreateDatabase(name, 0, null).use { db ->
                val entities = schema.getJSONArray("entities")
                for (index in 0 until entities.length()) {
                    val entity = entities.getJSONObject(index)
                    val tableName = entity.getString("tableName")
                    db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", tableName))
                    val indices = entity.optJSONArray("indices") ?: org.json.JSONArray()
                    for (i in 0 until indices.length()) db.execSQL(indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", tableName))
                }
                val setup = schema.getJSONArray("setupQueries")
                for (index in 0 until setup.length()) db.execSQL(setup.getString(index))
                db.execSQL("INSERT INTO projects (id, name, location, clientName, clientContact, budgetMinor, contractMinor, startDate, endDate, description, notes, status) VALUES (1, 'Site', '', '', '', NULL, NULL, '', '', '', '', 'Pending')")
                db.version = 4
            }
            val db = Room.databaseBuilder(context, KhaataDatabase::class.java, name).addMigrations(KhaataDatabase.MIGRATION_4_5, KhaataDatabase.MIGRATION_5_6, KhaataDatabase.MIGRATION_6_7, KhaataDatabase.MIGRATION_7_8, KhaataDatabase.MIGRATION_8_9, KhaataDatabase.MIGRATION_9_10, KhaataDatabase.MIGRATION_10_11).allowMainThreadQueries().build()
            try {
                db.openHelper.writableDatabase.query("SELECT name FROM projects WHERE id = 1").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("Site", cursor.getString(0))
                }
            } finally { db.close() }
        } finally { context.deleteDatabase(name) }
    }
}
