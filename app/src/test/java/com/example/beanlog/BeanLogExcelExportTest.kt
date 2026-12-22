package com.example.beanlog

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertTrue
import org.junit.Test

class BeanLogExcelExportTest {
    @Test
    fun workbookContainsSeparateSheetsAndNativeCellTypes() {
        val output = ByteArrayOutputStream()
        BeanLogExcelExport.writeWorkbook(
            listOf(
                BeanLogExcelExport.ExportSheet(
                    "Beans",
                    listOf(
                        listOf("Coffee name", "Dose (g)", "Liked"),
                        listOf("Ethiopia & <friends>", 18.5, true)
                    )
                ),
                BeanLogExcelExport.ExportSheet(
                    "Bags",
                    listOf(listOf("Weight (g)"), listOf(250))
                )
            ),
            output
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
            }
        }

        val workbook = entries["xl/workbook.xml"].orEmpty()
        val beans = entries["xl/worksheets/sheet1.xml"].orEmpty()
        val bags = entries["xl/worksheets/sheet2.xml"].orEmpty()
        assertTrue(workbook.contains("name=\"Beans\""))
        assertTrue(workbook.contains("name=\"Bags\""))
        assertTrue(beans.contains("<c r=\"B2\"><v>18.5</v></c>"))
        assertTrue(beans.contains("<c r=\"C2\" t=\"b\"><v>1</v></c>"))
        assertTrue(beans.contains("Ethiopia &amp; &lt;friends&gt;"))
        assertTrue(bags.contains("<c r=\"A2\"><v>250</v></c>"))
    }
}
