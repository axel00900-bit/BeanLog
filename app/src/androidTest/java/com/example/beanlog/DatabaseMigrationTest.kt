package com.example.beanlog

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    @Test
    fun upgradesOriginalVersionTwoDatabaseWithoutLosingCoffeeRecords() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "beanlog-migration-v2-test.db"
        context.deleteDatabase(databaseName)
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()

        val legacy = SQLiteDatabase.openOrCreateDatabase(file, null)
        legacy.execSQL(
            """CREATE TABLE Bean (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                roastery TEXT NOT NULL,
                roasteryCountry TEXT NOT NULL,
                name TEXT NOT NULL,
                flavourNotes TEXT NOT NULL,
                roastLevel TEXT NOT NULL,
                cuppingScore REAL,
                photoPath TEXT,
                coffeeInG REAL,
                coffeeOutG REAL,
                brewTimeSec INTEGER
            )"""
        )
        legacy.execSQL(
            """CREATE TABLE Bag (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                beanId INTEGER NOT NULL,
                roastDate TEXT NOT NULL,
                weightG INTEGER NOT NULL,
                price REAL NOT NULL,
                currency TEXT NOT NULL,
                lotNumber TEXT NOT NULL,
                FOREIGN KEY(beanId) REFERENCES Bean(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )"""
        )
        legacy.execSQL("CREATE INDEX index_Bag_beanId ON Bag(beanId)")
        legacy.execSQL(
            "INSERT INTO Bean (id, roastery, roasteryCountry, name, flavourNotes, roastLevel) " +
                "VALUES (7, 'Test Roastery', 'Denmark', 'Legacy coffee', 'Chocolate', 'Medium')"
        )
        legacy.execSQL(
            "INSERT INTO Bag (id, beanId, roastDate, weightG, price, currency, lotNumber) " +
                "VALUES (11, 7, '2026-01-01', 250, 12.5, 'EUR', 'LOT-1')"
        )
        legacy.version = 2
        legacy.close()

        val upgraded = AppDb.createForTest(context, databaseName)
        try {
            val beans = upgraded.dao().allBeans()
            val bags = upgraded.dao().allBags()
            assertEquals(1, beans.size)
            assertEquals(7L, beans.single().id)
            assertEquals("Legacy coffee", beans.single().name)
            assertEquals(1, bags.size)
            assertEquals(11L, bags.single().id)
            assertEquals(7L, bags.single().beanId)
            assertEquals(250.0, bags.single().remainingWeightG, 0.001)
        } finally {
            upgraded.close()
            context.deleteDatabase(databaseName)
        }
    }
}
