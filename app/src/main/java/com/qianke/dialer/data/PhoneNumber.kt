package com.qianke.dialer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "phone_numbers")
data class PhoneNumber(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val number: String,
    val importedAt: Long = System.currentTimeMillis()
)
