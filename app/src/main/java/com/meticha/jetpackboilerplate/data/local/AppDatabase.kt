package com.meticha.jetpackboilerplate.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.dao.TopicDao
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import com.meticha.jetpackboilerplate.data.local.entity.TopicEntity

@Database(
    entities = [TopicEntity::class, ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun topicDao(): TopicDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
}
