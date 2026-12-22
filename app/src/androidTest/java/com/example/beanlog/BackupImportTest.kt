package com.example.beanlog

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupImportTest {
    @Test
    fun backupImportAddsNewRecordsAndKeepsExistingRecords() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "beanlog-backup-import-test.db"
        context.deleteDatabase(databaseName)
        val database = AppDb.createForTest(context, databaseName)
        try {
            val dao = database.dao()
            val existingBeanId = dao.insertBean(
                Bean(roastery = "Existing Roastery", roasteryCountry = "Denmark", name = "Existing Bean")
            )
            val existingBagId = dao.insertBag(
                Bag(beanId = existingBeanId, roastDate = "2026-01-01", weightG = 250, price = 12.0, currency = "EUR")
            )
            val existingShotId = dao.insertShot(
                Shot(
                    bagId = existingBagId,
                    groundCoffeeG = 18.0,
                    yieldG = 36.0,
                    timeSec = 28,
                    pulledAtMillis = 123456L,
                    note = "Existing brew"
                )
            )

            val contents = BackupContents(
                beans = listOf(
                    Bean(
                        id = 77,
                        roastery = "Existing Roastery",
                        roasteryCountry = "Denmark",
                        name = "Existing Bean"
                    ),
                    Bean(
                        id = 88,
                        roastery = "New Roastery",
                        roasteryCountry = "Sweden",
                        name = "New Bean"
                    )
                ),
                bags = listOf(
                    Bag(
                        id = 99,
                        beanId = 77,
                        roastDate = "2026-01-01",
                        weightG = 250,
                        price = 12.0,
                        currency = "EUR"
                    ),
                    Bag(
                        id = 100,
                        beanId = 88,
                        roastDate = "2026-02-01",
                        weightG = 200,
                        price = 10.0,
                        currency = "EUR"
                    )
                ),
                shots = listOf(
                    Shot(
                        id = 111,
                        bagId = 99,
                        groundCoffeeG = 18.0,
                        yieldG = 36.0,
                        timeSec = 28,
                        pulledAtMillis = 123456L,
                        note = "Existing brew"
                    ),
                    Shot(
                        id = 112,
                        bagId = 100,
                        groundCoffeeG = 17.0,
                        yieldG = 34.0,
                        timeSec = 27,
                        pulledAtMillis = 234567L,
                        note = "New brew"
                    )
                ),
                photos = emptyMap()
            )

            val result = BeanLogBackup.restore(context, database, contents)

            assertEquals(1, result.beansAdded)
            assertEquals(1, result.bagsAdded)
            assertEquals(1, result.shotsAdded)
            assertEquals(2, dao.allBeans().size)
            assertEquals(2, dao.allBags().size)
            assertEquals(2, dao.allShots().size)
            assertTrue(dao.allBeans().any { it.id == existingBeanId })
            assertTrue(dao.allBags().any { it.id == existingBagId })
            assertTrue(dao.allShots().any { it.id == existingShotId })
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }
}
