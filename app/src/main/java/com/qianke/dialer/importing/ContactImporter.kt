package com.qianke.dialer.importing

import android.content.Context
import android.provider.ContactsContract
import com.qianke.dialer.data.PhoneNumber

object ContactImporter {
    fun importAll(context: Context): List<PhoneNumber> {
        val numbers = mutableListOf<PhoneNumber>()
        val seen = mutableSetOf<String>()

        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        ) ?: return emptyList()

        cursor.use {
            val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val name = if (nameIdx >= 0) it.getString(nameIdx).orEmpty() else ""
                val raw = if (numberIdx >= 0) it.getString(numberIdx).orEmpty() else ""
                val number = raw.filter { c -> c.isDigit() || c == '+' }
                if (number.isNotEmpty() && seen.add(number)) {
                    numbers.add(PhoneNumber(name = name, number = number))
                }
            }
        }
        return numbers
    }
}
