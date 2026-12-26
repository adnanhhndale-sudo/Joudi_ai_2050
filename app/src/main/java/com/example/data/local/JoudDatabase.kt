package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class JoudDatabase : RoomDatabase() {
    abstract fun joudDao(): JoudDao

    companion object {
        @Volatile
        private var instance: JoudDatabase? = null

        fun getInstance(context: Context): JoudDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JoudDatabase::class.java,
                    "joud_ai_2050.db"
                ).build().also { instance = it }
            }
        }
    }
}
