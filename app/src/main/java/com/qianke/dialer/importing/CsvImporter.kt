package com.qianke.dialer.importing

import android.content.Context
import android.net.Uri
import com.qianke.dialer.data.PhoneNumber
import java.io.BufferedReader
import java.io.InputStreamReader

object CsvImporter {
    private val phoneHeaderKeys = setOf("phone", "number", "mobile", "tel", "号码", "手机", "电话")

    fun import(context: Context, uri: Uri): List<PhoneNumber> {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedReader(InputStreamReader(input)).use { reader ->
                val lines = reader.readLines().filter { it.isNotBlank() }
                if (lines.isEmpty()) return emptyList()

                val delimiter = detectDelimiter(lines.first())
                val firstRow = parseRow(lines.first(), delimiter)
                val phoneColIndex = detectPhoneColumn(firstRow)
                val nameColIndex = detectNameColumn(firstRow, phoneColIndex)
                val hasHeader = phoneColIndex >= 0 && lines.size > 1

                val dataLines = if (hasHeader) lines.drop(1) else lines
                val effectivePhoneCol = if (phoneColIndex >= 0) phoneColIndex else 0

                return dataLines.mapNotNull { line ->
                    val cols = parseRow(line, delimiter)
                    val rawNumber = cols.getOrNull(effectivePhoneCol)?.trim().orEmpty()
                    val number = normalizeNumber(rawNumber)
                    if (number.isEmpty()) return@mapNotNull null

                    val name = if (nameColIndex >= 0) {
                        cols.getOrNull(nameColIndex)?.trim().orEmpty()
                    } else {
                        ""
                    }
                    PhoneNumber(name = name, number = number)
                }
            }
        }
        return emptyList()
    }

    private fun detectDelimiter(line: String): Char {
        return when {
            line.count { it == ',' } >= line.count { it == ';' } -> ','
            line.contains(';') -> ';'
            line.contains('\t') -> '\t'
            else -> ','
        }
    }

    private fun parseRow(line: String, delimiter: Char): List<String> {
        return line.split(delimiter).map { it.trim().trim('"') }
    }

    private fun detectPhoneColumn(cols: List<String>): Int {
        return cols.indexOfFirst { col ->
            phoneHeaderKeys.any { key -> col.equals(key, ignoreCase = true) }
        }
    }

    private fun detectNameColumn(cols: List<String>, phoneCol: Int): Int {
        val nameKeys = setOf("name", "姓名", "联系人", "客户")
        val byHeader = cols.indexOfFirst { col ->
            nameKeys.any { key -> col.equals(key, ignoreCase = true) }
        }
        if (byHeader >= 0) return byHeader
        return if (phoneCol == 0 && cols.size > 1) 1 else if (phoneCol == 1) 0 else -1
    }

    private fun normalizeNumber(raw: String): String {
        return raw.filter { it.isDigit() || it == '+' }
    }
}
