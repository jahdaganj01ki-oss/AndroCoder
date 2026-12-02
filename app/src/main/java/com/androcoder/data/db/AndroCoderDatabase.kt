package com.androcoder.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        ProjectEntity::class,
        UsageEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AndroCoderDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun projectDao(): ProjectDao
    abstract fun usageDao(): UsageDao

    companion object {
        fun build(context: Context): AndroCoderDatabase =
            Room.databaseBuilder(context, AndroCoderDatabase::class.java, "androcoder.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}