package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history_entries",
    indices = [Index(value = ["timestamp"]), Index(value = ["isPinned"])]
)
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val mode: String = "STANDARD",
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val note: String = ""
)

@Entity(
    tableName = "user_constants",
    indices = [Index(value = ["name"], unique = true)]
)
data class UserConstant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val valueText: String,
    val description: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
