package com.qianke.dialer.importing

import android.content.Context
import android.net.Uri
import com.qianke.dialer.data.PhoneNumber
import org.dhatim.fastexcel.reader.ReadableWorkbook
import java.io.InputStream

object XlsxImporter {
    private val phoneHeaderKeys = setOf("phone", "number", "mobile", "tel", "号码", "手机", "电话")
    private val nameHeaderKeys = setOf("name", "姓名", "联系人", "客户")

    fun import(context: Context, uri: Uri): List<PhoneNumber> {
        context.contentResolver.openInputStream(uri)?.use { input ->
            return parseXlsx(input)
        }
        return emptyList()
    }

    private fun parseXlsx(input: InputStream): List<PhoneNumber> {
        ReadableWorkbook(input).use { workbook ->
            val sheet = workbook.firstSheet
            val rows = sheet.openStream().toList()
            if (rows.isEmpty()) return emptyList()

            val headerRow = rows.first()
            val headers = headerRow.map { it?.text?.trim().orEmpty() }
            val phoneCol = headers.indexOfFirst { h ->
                phoneHeaderKeys.any { key -> h.equals(key, ignoreCase = true) }
            }
            val nameCol = headers.indexOfFirst { h ->
                nameHeaderKeys.any { key -> h.equals(key, ignoreCase = true) }
            }

            val hasHeader = phoneCol >= 0
            val dataRows = if (hasHeader) rows.drop(1) else rows
            val effectivePhoneCol = if (phoneCol >= 0) phoneCol else 0
            val effectiveNameCol = when {
                nameCol >= 0 -> nameCol
                effectivePhoneCol == 0 && headers.size > 1 -> 1
                effectivePhoneCol == 1 -> 0
                else -> -1
            }

            return dataRows.mapNotNull { row ->
                val cols = row.map { it?.text?.trim().orEmpty() }
                val rawNumber = cols.getOrNull(effectivePhoneCol).orEmpty()
                val number = rawNumber.filter { it.isDigit() || it == '+' }
                if (number.isEmpty()) return@mapNotNull null

                val name = if (effectiveNameCol >= 0) {
                    cols.getOrNull(effectiveNameCol).orEmpty()
                } else {
                    ""
                }
                PhoneNumber(name = name, number = number)
            }
        }
    }
}
