package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HistoryEntry::class, UserConstant::class],
    version = 1,
    exportSchema = false
)
abstract class CalcDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun userConstantDao(): UserConstantDao

    companion object {
        @Volatile
        private var instance: CalcDatabase? = null

        fun getInstance(context: Context): CalcDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalcDatabase::class.java,
                    "slatecalc_offline.db"
                ).build().also { instance = it }
            }
        }
    }
}
