package com.example.beanlog

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Portable Office Open XML workbook with one worksheet per record type. */
object BeanLogExcelExport {
    internal data class ExportSheet(val name: String, val rows: List<List<Any?>>)

    suspend fun write(dao: BeanDao, output: OutputStream) {
        val beans = dao.allBeans()
        val bags = dao.allBags()
        val shots = dao.allShots()
        val sheets = listOf(
            ExportSheet("Beans", listOf(
                listOf("Bean ID", "Roastery", "Roastery country", "Coffee name", "Flavour notes", "Roast level", "Cupping score", "Origin", "Farm", "Region", "Variety", "Processing", "Liked", "Recommended dose (g)", "Recommended yield (g)", "Recommended brew time (sec)")
            ) + beans.map { b ->
                listOf(b.id, b.roastery, b.roasteryCountry, b.name, b.flavourNotes, b.roastLevel, b.cuppingScore, b.origin, b.farm, b.region, b.variety, b.processing, b.liked, b.coffeeInG, b.coffeeOutG, b.brewTimeSec)
            }),
            ExportSheet("Bags", listOf(
                listOf("Bag ID", "Bean ID", "Roast date", "Original weight (g)", "Remaining weight (g)", "Price", "Currency", "Lot number", "Finished", "Recommended grind setting", "Liked", "Last brew timestamp (ms)")
            ) + bags.map { b ->
                listOf(b.id, b.beanId, b.roastDate, b.weightG, b.remainingWeightG, b.price, b.currency, b.lotNumber, b.isFinished, b.recommendedGrindSetting, b.liked, b.lastBrewAtMillis)
            }),
            ExportSheet("Brews", listOf(
                listOf("Brew ID", "Bag ID", "Dose (g)", "Yield (g)", "Time (sec)", "Grind setting", "Liked", "Brew timestamp (ms)", "Notes")
            ) + shots.map { s ->
                listOf(s.id, s.bagId, s.groundCoffeeG, s.yieldG, s.timeSec, s.grindSetting, s.liked, s.pulledAtMillis, s.note)
            })
        )
        writeWorkbook(sheets, output)
    }

    /** Kept separate so the generated OOXML can be tested without a database. */
    internal fun writeWorkbook(sheets: List<ExportSheet>, output: OutputStream) {
        require(sheets.isNotEmpty()) { "A workbook must contain at least one worksheet." }
        require(sheets.map { it.name }.distinct().size == sheets.size) { "Worksheet names must be unique." }
        require(sheets.all { it.name.isNotBlank() && it.name.length <= 31 && it.name.none { c -> c in "[]:*?\\\\/" } }) {
            "Worksheet names must follow Excel naming rules."
        }

        ZipOutputStream(output.buffered()).use { zip ->
            fun entry(name: String, value: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(value.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
""" + sheets.indices.joinToString("") { i -> "<Override PartName=\"/xl/worksheets/sheet" + (i + 1) + ".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" } + "</Types>")
            entry("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""")
            entry("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets>""" + sheets.mapIndexed { i, sheet -> "<sheet name=\"" + xml(sheet.name) + "\" sheetId=\"" + (i + 1) + "\" r:id=\"rId" + (i + 1) + "\"/>" }.joinToString("") + "</sheets></workbook>")
            entry("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
""" + sheets.indices.joinToString("") { i -> "<Relationship Id=\"rId" + (i + 1) + "\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet" + (i + 1) + ".xml\"/>" } + "</Relationships>")
            sheets.forEachIndexed { index, sheet ->
                val xmlSheet = StringBuilder("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                sheet.rows.forEachIndexed { rowIndex, row ->
                    xmlSheet.append("<row r=\"").append(rowIndex + 1).append("\">")
                    row.forEachIndexed { colIndex, value ->
                        val ref = columnName(colIndex + 1) + (rowIndex + 1)
                        when (value) {
                            null -> Unit
                            is Boolean -> xmlSheet.append("<c r=\"").append(ref).append("\" t=\"b\"><v>").append(if (value) 1 else 0).append("</v></c>")
                            is Number -> {
                                val numeric = value.toString()
                                if (numeric.toDoubleOrNull()?.isFinite() == true) {
                                    xmlSheet.append("<c r=\"").append(ref).append("\"><v>").append(numeric).append("</v></c>")
                                } else {
                                    xmlSheet.append(inlineStringCell(ref, numeric))
                                }
                            }
                            else -> xmlSheet.append(inlineStringCell(ref, value.toString()))
                        }
                    }
                    xmlSheet.append("</row>")
                }
                xmlSheet.append("</sheetData></worksheet>")
                entry("xl/worksheets/sheet" + (index + 1) + ".xml", xmlSheet.toString())
            }
        }
    }

    private fun inlineStringCell(ref: String, value: String) =
        "<c r=\"" + ref + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">" + xml(value) + "</t></is></c>"

    private fun xml(value: String): String = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
        .filter { it == '\\t' || it == '\\n' || it == '\\r' || it >= ' ' }

    private fun columnName(number: Int): String {
        var n = number
        val result = StringBuilder()
        while (n > 0) {
            val remainder = (n - 1) % 26
            result.append(('A'.code + remainder).toChar())
            n = (n - 1) / 26
        }
        return result.reverse().toString()
    }
}
