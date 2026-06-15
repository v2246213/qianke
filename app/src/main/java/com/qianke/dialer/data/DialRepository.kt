package com.qianke.dialer.data

import kotlinx.coroutines.flow.Flow

class DialRepository(private val dao: PhoneNumberDao) {
    fun observeNumbers(): Flow<List<PhoneNumber>> = dao.observeAll()

    fun observeCount(): Flow<Int> = dao.observeCount()

    suspend fun getAllNumbers(): List<PhoneNumber> = dao.getAll()

    suspend fun importNumbers(numbers: List<PhoneNumber>) {
        if (numbers.isNotEmpty()) {
            dao.insertAll(numbers)
        }
    }

    suspend fun clearAll() = dao.clearAll()
}
