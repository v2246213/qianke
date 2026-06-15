package com.qianke.dialer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhoneNumberDao {
    @Query("SELECT * FROM phone_numbers ORDER BY id ASC")
    fun observeAll(): Flow<List<PhoneNumber>>

    @Query("SELECT * FROM phone_numbers ORDER BY id ASC")
    suspend fun getAll(): List<PhoneNumber>

    @Query("SELECT COUNT(*) FROM phone_numbers")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(numbers: List<PhoneNumber>)

    @Query("DELETE FROM phone_numbers")
    suspend fun clearAll()
}
