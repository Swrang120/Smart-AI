package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.UserMemoryInsight

@Database(
    entities = [ChatMessage::class, UserMemoryInsight::class],
    version = 2,
    exportSchema = false
)
abstract class AuraDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: AuraDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Safely add new columns to chat_messages with sensible defaults
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN messageStatus TEXT NOT NULL DEFAULT 'SENT'")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN errorMessage TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN retryCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN clientMessageId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN paymentStatus TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")

                // Safely add new columns to user_memory_insights with sensible defaults
                db.execSQL("ALTER TABLE user_memory_insights ADD COLUMN source TEXT NOT NULL DEFAULT 'user_approved'")
                db.execSQL("ALTER TABLE user_memory_insights ADD COLUMN confidence REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE user_memory_insights ADD COLUMN userApproved INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_memory_insights ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context): AuraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AuraDatabase::class.java,
                    "aura_companion_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
