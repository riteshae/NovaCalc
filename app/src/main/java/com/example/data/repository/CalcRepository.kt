package com.example.data.repository

import com.example.data.local.HistoryDao
import com.example.data.local.HistoryEntry
import com.example.data.local.HistoryExportCodec
import com.example.data.local.UserConstant
import com.example.data.local.UserConstantDao
import kotlinx.coroutines.flow.Flow

class CalcRepository(
    private val historyDao: HistoryDao,
    private val constantDao: UserConstantDao
) {
    fun observeHistory(query: String = ""): Flow<List<HistoryEntry>> {
        val q = query.trim()
        return if (q.isEmpty()) historyDao.observeAll() else historyDao.search(q)
    }

    suspend fun saveHistory(expression: String, result: String, mode: String, note: String = "") {
        if (expression.isBlank() || result.isBlank()) return
        historyDao.insert(
            HistoryEntry(
                expression = expression.trim(),
                result = result.trim(),
                mode = mode,
                timestamp = System.currentTimeMillis(),
                note = note
            )
        )
    }

    suspend fun togglePin(entry: HistoryEntry) {
        historyDao.setPinned(entry.id, !entry.isPinned)
    }

    suspend fun deleteHistory(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearAllHistory() {
        historyDao.clearAll()
    }

    suspend fun exportHistoryJson(): String = HistoryExportCodec.toJson(historyDao.getAllSnapshot())

    suspend fun exportHistoryCsv(): String = HistoryExportCodec.toCsv(historyDao.getAllSnapshot())

    suspend fun importHistoryJson(json: String): Int {
        val parsed = HistoryExportCodec.fromJson(json)
        if (parsed.isNotEmpty()) {
            historyDao.insertAll(parsed)
        }
        return parsed.size
    }

    fun observeConstants(): Flow<List<UserConstant>> = constantDao.observeAll()

    suspend fun saveConstant(constant: UserConstant) {
        constantDao.upsert(constant.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteConstant(id: Long) {
        constantDao.deleteById(id)
    }
}
