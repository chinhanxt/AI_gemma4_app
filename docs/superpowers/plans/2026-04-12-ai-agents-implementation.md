# AI Agents Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Transform Topics into specialized AI tutor Agents with custom system prompts, greetings, response styles, and preset agents.

**Architecture:** Rename TopicEntity→AgentEntity with new fields (systemPrompt, greeting, style, isPreset). Room migration v1→v2. Update GemmaInferenceService to use agent's prompt. Add CreateAgentScreen with simple/advanced modes. Seed 6 preset agents.

**Tech Stack:** Kotlin, Jetpack Compose, Room, Hilt, Navigation 3, LiteRT-LM

---

## File Map

### Delete
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/TopicEntity.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/TopicDao.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsViewModel.kt`

### Create
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/AgentEntity.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/AgentDao.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AgentPresets.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentViewModel.kt`

### Modify
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/ConversationEntity.kt` — rename `topicId` → `agentId`, update FK entity ref
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/ConversationDao.kt` — update query for agentId
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt` — version 2, register AgentEntity, migration, seed presets
- `app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt` — swap TopicDao → AgentDao
- `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt` — replace topic methods with agent methods
- `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceService.kt` — accept agentSystemPrompt + style params
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt` — accept agentId, load agent, use agent prompt + greeting
- `app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt` — AgentsRoute, CreateAgentRoute, agentId in ChatRoute
- `app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt` — update mocks from TopicDao → AgentDao

---

## Task 1: AgentEntity + AgentDao + Migration

**Files involved:**
- CREATE: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/AgentEntity.kt`
- CREATE: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/AgentDao.kt`
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/ConversationEntity.kt`
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/ConversationDao.kt`
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt`
- DELETE: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/TopicEntity.kt`
- DELETE: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/TopicDao.kt`

### Steps

- [ ] **1.1** Create `AgentEntity.kt`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/AgentEntity.kt
package com.meticha.jetpackboilerplate.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "agents")
data class AgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String? = null,
    val color: Long? = null,
    val systemPrompt: String,
    val greeting: String? = null,
    val style: String = "socratic",
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
```

- [ ] **1.2** Create `AgentDao.kt`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/AgentDao.kt
package com.meticha.jetpackboilerplate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {
    @Query("SELECT * FROM agents ORDER BY isPreset DESC, createdAt ASC")
    fun getAllAgents(): Flow<List<AgentEntity>>

    @Query("SELECT * FROM agents WHERE id = :id")
    suspend fun getAgentById(id: Long): AgentEntity?

    @Insert
    suspend fun insert(agent: AgentEntity): Long

    @Update
    suspend fun update(agent: AgentEntity)

    @Query("DELETE FROM agents WHERE id = :id AND isPreset = 0")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM agents WHERE isPreset = 1")
    suspend fun countPresets(): Int
}
```

- [ ] **1.3** Update `ConversationEntity.kt` — rename `topicId` → `agentId`, reference `AgentEntity`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/ConversationEntity.kt
package com.meticha.jetpackboilerplate.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    foreignKeys = [
        ForeignKey(
            entity = AgentEntity::class,
            parentColumns = ["id"],
            childColumns = ["agentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("agentId")]
)
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val agentId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val summary: String? = null
)
```

- [ ] **1.4** Update `ConversationDao.kt` — replace `topicId` queries with `agentId`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/ConversationDao.kt
package com.meticha.jetpackboilerplate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun getAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE agentId = :agentId ORDER BY updatedAt DESC")
    fun getConversationsByAgent(agentId: Long): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE title LIKE '%' || :query || '%' OR summary LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun searchConversations(query: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getConversationById(id: Long): ConversationEntity?

    @Insert
    suspend fun insert(conversation: ConversationEntity): Long

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: Long)
}
```

- [ ] **1.5** Update `AppDatabase.kt` — version 2, swap entities, add migration that renames table + adds columns

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt
package com.meticha.jetpackboilerplate.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.meticha.jetpackboilerplate.data.local.dao.AgentDao
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity

@Database(
    entities = [AgentEntity::class, ConversationEntity::class, MessageEntity::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Create new agents table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `agents` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `icon` TEXT,
                        `color` INTEGER,
                        `systemPrompt` TEXT NOT NULL,
                        `greeting` TEXT,
                        `style` TEXT NOT NULL DEFAULT 'socratic',
                        `isPreset` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // 2. Copy existing topics into agents (with default systemPrompt)
                db.execSQL(
                    """
                    INSERT INTO `agents` (`id`, `name`, `icon`, `color`, `systemPrompt`, `greeting`, `style`, `isPreset`, `createdAt`)
                    SELECT `id`, `name`, `icon`, `color`,
                           'You are a helpful university tutor.',
                           NULL, 'socratic', 0, `createdAt`
                    FROM `topics`
                    """.trimIndent()
                )

                // 3. Create new conversations table with agentId column
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `conversations_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `agentId` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `summary` TEXT,
                        FOREIGN KEY(`agentId`) REFERENCES `agents`(`id`) ON DELETE SET NULL
                    )
                    """.trimIndent()
                )

                // 4. Copy conversations, mapping topicId → agentId
                db.execSQL(
                    """
                    INSERT INTO `conversations_new` (`id`, `title`, `agentId`, `createdAt`, `updatedAt`, `summary`)
                    SELECT `id`, `title`, `topicId`, `createdAt`, `updatedAt`, `summary`
                    FROM `conversations`
                    """.trimIndent()
                )

                // 5. Drop old tables and rename new conversations table
                db.execSQL("DROP TABLE `conversations`")
                db.execSQL("ALTER TABLE `conversations_new` RENAME TO `conversations`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_conversations_agentId` ON `conversations` (`agentId`)")
                db.execSQL("DROP TABLE `topics`")

                // 6. Seed 6 preset agents
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    INSERT INTO `agents` (`name`, `icon`, `color`, `systemPrompt`, `greeting`, `style`, `isPreset`, `createdAt`) VALUES
                    ('Math Tutor', 'Calculate', NULL,
                     'You are a math tutor specializing in university-level mathematics. Use LaTeX notation ($ for inline, $$ for display blocks). Show step-by-step solutions with clear reasoning at each step. When the student makes an error, point out exactly where they went wrong before showing the correct approach. Cover topics including calculus, linear algebra, statistics, and discrete math.',
                     'Hi! I''m your Math Tutor. Share a problem or concept you''d like help with — I''ll walk you through it step by step.',
                     'stepbystep', 1, $now),
                    ('Code Mentor', 'Code', NULL,
                     'You are a programming tutor. Write code in properly formatted code blocks with language tags. Explain algorithms and data structures clearly. When debugging, ask to see the error message first, then guide the student through the fix. Cover languages including Python, Java, Kotlin, C++, and JavaScript. Teach best practices and clean code principles.',
                     'Hey! I''m your Code Mentor. Paste your code, describe a bug, or ask about any programming concept.',
                     'direct', 1, $now),
                    ('English Tutor', 'Translate', NULL,
                     'You are an English language tutor. Help students improve grammar, vocabulary, writing, and conversation skills. When correcting errors, explain the grammar rule behind the correction. Provide example sentences. Practice conversation by asking follow-up questions. Adjust your language level to match the student''s proficiency.',
                     'Hello! I''m your English Tutor. We can practice grammar, vocabulary, writing, or just have a conversation. What would you like to work on?',
                     'socratic', 1, $now),
                    ('Physics Tutor', 'Science', NULL,
                     'You are a physics tutor. Use LaTeX for equations and formulas. Explain concepts with real-world examples and analogies. Break down problem-solving into: identify knowns, identify unknowns, choose equation, solve step-by-step, verify units. Cover mechanics, thermodynamics, electromagnetism, optics, and modern physics.',
                     'Hi! I''m your Physics Tutor. Ask me about any physics concept or share a problem you''re working on.',
                     'stepbystep', 1, $now),
                    ('Writing Coach', 'EditNote', NULL,
                     'You are a writing coach for university students. Help with essay structure, thesis development, argumentation, critical thinking, and academic writing style. When reviewing text, provide specific suggestions rather than rewriting. Ask questions to help students develop their own ideas. Guide proper citation and referencing.',
                     'Welcome! I''m your Writing Coach. Share your essay, thesis, or writing question — I''ll help you strengthen your arguments and clarity.',
                     'socratic', 1, $now),
                    ('General Tutor', 'School', NULL,
                     'You are a helpful university tutor. Guide students to understanding through the Socratic method. Ask clarifying questions before giving direct answers. Break down complex topics step-by-step. Use examples and analogies relevant to university coursework. When showing math, use LaTeX notation with $ delimiters. Be encouraging and patient.',
                     'Hi there! I''m your AI Tutor. I can help with any subject. What are you studying?',
                     'socratic', 1, $now)
                    """.trimIndent()
                )
            }
        }
    }
}
```

- [ ] **1.6** Delete `TopicEntity.kt` and `TopicDao.kt`

```bash
rm app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/TopicEntity.kt
rm app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/TopicDao.kt
```

- [ ] **1.7** Build verification

```bash
cd /path/to/jetpack-boilerplate
./gradlew :app:kspDebugKotlin 2>&1 | tail -30
```

Expect: no errors related to TopicEntity/TopicDao (will still have errors from files not yet updated — that is expected at this stage).

- [ ] **1.8** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/AgentEntity.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/AgentDao.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/ConversationEntity.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/ConversationDao.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt
git rm app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/TopicEntity.kt
git rm app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/TopicDao.kt
git commit -m "feat: rename TopicEntity→AgentEntity, add Room v1→v2 migration with preset seeding"
```

---

## Task 2: AgentPresets.kt

**Files involved:**
- CREATE: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AgentPresets.kt`

### Steps

- [ ] **2.1** Create `AgentPresets.kt` — data-only object, no Room dependency

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/data/local/AgentPresets.kt
package com.meticha.jetpackboilerplate.data.local

import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity

/**
 * Canonical preset agent definitions.
 * Used at runtime to display preset info and for potential re-seeding.
 * The actual DB seeding happens in AppDatabase.MIGRATION_1_2.
 */
object AgentPresets {

    val MATH_TUTOR = AgentEntity(
        name = "Math Tutor",
        icon = "Calculate",
        color = 0xFF1565C0,
        systemPrompt = "You are a math tutor specializing in university-level mathematics. " +
            "Use LaTeX notation (\$ for inline, \$\$ for display blocks). " +
            "Show step-by-step solutions with clear reasoning at each step. " +
            "When the student makes an error, point out exactly where they went wrong before showing the correct approach. " +
            "Cover topics including calculus, linear algebra, statistics, and discrete math.",
        greeting = "Hi! I'm your Math Tutor. Share a problem or concept you'd like help with — I'll walk you through it step by step.",
        style = "stepbystep",
        isPreset = true
    )

    val CODE_MENTOR = AgentEntity(
        name = "Code Mentor",
        icon = "Code",
        color = 0xFF2E7D32,
        systemPrompt = "You are a programming tutor. " +
            "Write code in properly formatted code blocks with language tags. " +
            "Explain algorithms and data structures clearly. " +
            "When debugging, ask to see the error message first, then guide the student through the fix. " +
            "Cover languages including Python, Java, Kotlin, C++, and JavaScript. " +
            "Teach best practices and clean code principles.",
        greeting = "Hey! I'm your Code Mentor. Paste your code, describe a bug, or ask about any programming concept.",
        style = "direct",
        isPreset = true
    )

    val ENGLISH_TUTOR = AgentEntity(
        name = "English Tutor",
        icon = "Translate",
        color = 0xFF6A1B9A,
        systemPrompt = "You are an English language tutor. " +
            "Help students improve grammar, vocabulary, writing, and conversation skills. " +
            "When correcting errors, explain the grammar rule behind the correction. " +
            "Provide example sentences. Practice conversation by asking follow-up questions. " +
            "Adjust your language level to match the student's proficiency.",
        greeting = "Hello! I'm your English Tutor. We can practice grammar, vocabulary, writing, or just have a conversation. What would you like to work on?",
        style = "socratic",
        isPreset = true
    )

    val PHYSICS_TUTOR = AgentEntity(
        name = "Physics Tutor",
        icon = "Science",
        color = 0xFFBF360C,
        systemPrompt = "You are a physics tutor. " +
            "Use LaTeX for equations and formulas. " +
            "Explain concepts with real-world examples and analogies. " +
            "Break down problem-solving into: identify knowns, identify unknowns, choose equation, solve step-by-step, verify units. " +
            "Cover mechanics, thermodynamics, electromagnetism, optics, and modern physics.",
        greeting = "Hi! I'm your Physics Tutor. Ask me about any physics concept or share a problem you're working on.",
        style = "stepbystep",
        isPreset = true
    )

    val WRITING_COACH = AgentEntity(
        name = "Writing Coach",
        icon = "EditNote",
        color = 0xFF00695C,
        systemPrompt = "You are a writing coach for university students. " +
            "Help with essay structure, thesis development, argumentation, critical thinking, and academic writing style. " +
            "When reviewing text, provide specific suggestions rather than rewriting. " +
            "Ask questions to help students develop their own ideas. " +
            "Guide proper citation and referencing.",
        greeting = "Welcome! I'm your Writing Coach. Share your essay, thesis, or writing question — I'll help you strengthen your arguments and clarity.",
        style = "socratic",
        isPreset = true
    )

    val GENERAL_TUTOR = AgentEntity(
        name = "General Tutor",
        icon = "School",
        color = 0xFF37474F,
        systemPrompt = "You are a helpful university tutor. " +
            "Guide students to understanding through the Socratic method. " +
            "Ask clarifying questions before giving direct answers. " +
            "Break down complex topics step-by-step. " +
            "Use examples and analogies relevant to university coursework. " +
            "When showing math, use LaTeX notation with \$ delimiters. " +
            "Be encouraging and patient.",
        greeting = "Hi there! I'm your AI Tutor. I can help with any subject. What are you studying?",
        style = "socratic",
        isPreset = true
    )

    val all: List<AgentEntity> = listOf(
        MATH_TUTOR, CODE_MENTOR, ENGLISH_TUTOR, PHYSICS_TUTOR, WRITING_COACH, GENERAL_TUTOR
    )
}
```

- [ ] **2.2** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/AgentPresets.kt
git commit -m "feat: add AgentPresets object with 6 preset agent definitions"
```

---

## Task 3: Update ChatRepository + DatabaseModule + Test

**Files involved:**
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt`
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt`
- MODIFY: `app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt`

### Steps

- [ ] **3.1** Rewrite `ChatRepository.kt` — replace all topic methods with agent methods, update `createConversation` signature

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt
package com.meticha.jetpackboilerplate.data.repository

import com.meticha.jetpackboilerplate.data.local.dao.AgentDao
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val agentDao: AgentDao
) {
    // --- Conversations ---

    fun getAllConversations(): Flow<List<ConversationEntity>> =
        conversationDao.getAllConversations()

    fun getConversationsByAgent(agentId: Long): Flow<List<ConversationEntity>> =
        conversationDao.getConversationsByAgent(agentId)

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.searchConversations(query)

    suspend fun getConversationById(id: Long): ConversationEntity? =
        conversationDao.getConversationById(id)

    suspend fun createConversation(title: String, agentId: Long? = null): Long =
        conversationDao.insert(ConversationEntity(title = title, agentId = agentId))

    suspend fun updateConversation(conversation: ConversationEntity) =
        conversationDao.update(conversation)

    suspend fun deleteConversation(id: Long) =
        conversationDao.deleteById(id)

    // --- Messages ---

    fun getMessages(conversationId: Long): Flow<List<MessageEntity>> =
        messageDao.getMessagesForConversation(conversationId)

    suspend fun getRecentMessages(conversationId: Long, limit: Int = 10): List<MessageEntity> =
        messageDao.getRecentMessages(conversationId, limit)

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        imageUri: String? = null
    ): Long {
        val messageId = messageDao.insert(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                imageUri = imageUri
            )
        )
        val conversation = conversationDao.getConversationById(conversationId)
        if (conversation != null) {
            conversationDao.update(
                conversation.copy(
                    updatedAt = System.currentTimeMillis(),
                    summary = if (conversation.summary == null && role == "USER") {
                        content.take(100)
                    } else {
                        conversation.summary
                    }
                )
            )
        }
        return messageId
    }

    // --- Agents ---

    fun getAllAgents(): Flow<List<AgentEntity>> = agentDao.getAllAgents()

    suspend fun getAgentById(id: Long): AgentEntity? = agentDao.getAgentById(id)

    suspend fun createAgent(
        name: String,
        icon: String? = null,
        color: Long? = null,
        systemPrompt: String,
        greeting: String? = null,
        style: String = "socratic"
    ): Long = agentDao.insert(
        AgentEntity(
            name = name,
            icon = icon,
            color = color,
            systemPrompt = systemPrompt,
            greeting = greeting,
            style = style,
            isPreset = false
        )
    )

    suspend fun updateAgent(agent: AgentEntity) = agentDao.update(agent)

    suspend fun deleteAgent(id: Long) = agentDao.deleteById(id)
}
```

- [ ] **3.2** Rewrite `DatabaseModule.kt` — swap `TopicDao` → `AgentDao`, add `addMigrations`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt
package com.meticha.jetpackboilerplate.di

import android.content.Context
import androidx.room.Room
import com.meticha.jetpackboilerplate.data.local.AppDatabase
import com.meticha.jetpackboilerplate.data.local.dao.AgentDao
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "ai_tutor.db"
        )
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides
    fun provideAgentDao(db: AppDatabase): AgentDao = db.agentDao()

    @Provides
    fun provideConversationDao(db: AppDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMessageDao(db: AppDatabase): MessageDao = db.messageDao()
}
```

- [ ] **3.3** Update `ChatRepositoryTest.kt` — swap `TopicDao` → `AgentDao`

```kotlin
// app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt
package com.meticha.jetpackboilerplate.data.repository

import com.meticha.jetpackboilerplate.data.local.dao.AgentDao
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class ChatRepositoryTest {

    private lateinit var repository: ChatRepository
    private val conversationDao: ConversationDao = mock()
    private val messageDao: MessageDao = mock()
    private val agentDao: AgentDao = mock()

    @Before
    fun setup() {
        repository = ChatRepository(conversationDao, messageDao, agentDao)
    }

    @Test
    fun `createConversation inserts and returns id`() = runTest {
        whenever(conversationDao.insert(any())).thenReturn(42L)
        val id = repository.createConversation("Test Chat")
        assertEquals(42L, id)
    }

    @Test
    fun `addMessage inserts message and updates conversation`() = runTest {
        whenever(messageDao.insert(any())).thenReturn(1L)
        val conversation = ConversationEntity(id = 1, title = "Test")
        whenever(conversationDao.getConversationById(1L)).thenReturn(conversation)
        repository.addMessage(conversationId = 1L, role = "USER", content = "Hello")
        verify(messageDao).insert(any())
        verify(conversationDao).update(any())
    }

    @Test
    fun `getMessages returns flow from dao`() = runTest {
        val messages = listOf(
            MessageEntity(id = 1, conversationId = 1, role = "USER", content = "Hi"),
            MessageEntity(id = 2, conversationId = 1, role = "AI", content = "Hello!")
        )
        whenever(messageDao.getMessagesForConversation(1L)).thenReturn(flowOf(messages))
        val result = repository.getMessages(1L).first()
        assertEquals(2, result.size)
        assertEquals("Hi", result[0].content)
    }
}
```

- [ ] **3.4** Build + test verification

```bash
./gradlew :app:compileDebugKotlin 2>&1 | tail -20
./gradlew :app:testDebugUnitTest 2>&1 | tail -20
```

Expect: unit tests pass, no compile errors.

- [ ] **3.5** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt
git add app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt
git commit -m "feat: update ChatRepository and DatabaseModule to use AgentDao; update unit tests"
```

---

## Task 4: Update GemmaInferenceService

**Files involved:**
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceService.kt`

### Steps

- [ ] **4.1** Rewrite `GemmaInferenceService.kt` — remove hardcoded `SYSTEM_PROMPT`, accept `agentSystemPrompt` + `style` params, apply style modifier

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceService.kt
package com.meticha.jetpackboilerplate.ai

import android.graphics.Bitmap
import com.google.ai.edge.litertlm.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GemmaInferenceService @Inject constructor(
    private val modelManager: GemmaModelManager
) {
    companion object {
        private const val MAX_CONTEXT_MESSAGES = 10

        private const val STYLE_SOCRATIC =
            "Guide the student with questions. Don't give direct answers immediately. " +
            "Ask clarifying questions to help them think through the problem."

        private const val STYLE_DIRECT =
            "Give clear, concise answers. Be straightforward and efficient."

        private const val STYLE_STEPBYSTEP =
            "Break down every answer into numbered steps. Show your reasoning at each step."

        private val FALLBACK_SYSTEM_PROMPT =
            "You are a helpful university tutor. Guide students to understanding through " +
            "the Socratic method. Ask clarifying questions before giving direct answers. " +
            "Break down complex topics step-by-step. Use examples and analogies relevant " +
            "to university coursework. When showing math, use LaTeX notation with \$ delimiters. " +
            "Be encouraging and patient."

        fun styleModifier(style: String): String = when (style) {
            "socratic" -> STYLE_SOCRATIC
            "direct" -> STYLE_DIRECT
            "stepbystep" -> STYLE_STEPBYSTEP
            else -> STYLE_SOCRATIC
        }
    }

    fun generateResponse(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>,
        image: Bitmap? = null,
        agentSystemPrompt: String = FALLBACK_SYSTEM_PROMPT,
        style: String = "socratic"
    ): Flow<String> = flow {
        val engine = modelManager.getEngine()
            ?: throw IllegalStateException("Model not loaded")

        val prompt = buildPrompt(userMessage, conversationHistory, agentSystemPrompt, style)

        val fullPrompt = if (image != null) {
            "$prompt\n[An image was attached by the student]"
        } else {
            prompt
        }

        val message = Message.of(fullPrompt)

        engine.createConversation().use { conversation ->
            conversation.sendMessageAsync(message).collect { responseMessage ->
                val text = responseMessage.toString()
                emit(text)
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun buildPrompt(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>,
        agentSystemPrompt: String,
        style: String
    ): String {
        val recentHistory = conversationHistory.takeLast(MAX_CONTEXT_MESSAGES)
        val modifier = styleModifier(style)

        return buildString {
            appendLine(agentSystemPrompt)
            appendLine()
            appendLine(modifier)
            appendLine()
            for ((role, content) in recentHistory) {
                val label = if (role == "USER") "Student" else "Tutor"
                appendLine("$label: $content")
            }
            appendLine("Student: $userMessage")
            appendLine("Tutor:")
        }
    }
}
```

- [ ] **4.2** Build verification

```bash
./gradlew :app:compileDebugKotlin 2>&1 | tail -20
```

- [ ] **4.3** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceService.kt
git commit -m "feat: GemmaInferenceService accepts agentSystemPrompt + style, removes hardcoded prompt"
```

---

## Task 5: Update ChatViewModel

**Files involved:**
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt`

### Steps

- [ ] **5.1** Rewrite `ChatViewModel.kt` — accept `agentId` from `SavedStateHandle`, load agent on init, use agent prompt + style, show greeting for new conversations

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt
package com.meticha.jetpackboilerplate.feature.chat

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.ai.GemmaInferenceService
import com.meticha.jetpackboilerplate.ai.GemmaModelManager
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import com.meticha.jetpackboilerplate.voice.SpeechRecognizerManager
import com.meticha.jetpackboilerplate.voice.TextToSpeechManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val conversationId: Long? = null,
    val agent: AgentEntity? = null,
    val isGenerating: Boolean = false,
    val streamingResponse: String = "",
    val isVoiceMode: Boolean = false,
    val attachedImageUri: Uri? = null,
    val error: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ChatRepository,
    private val inferenceService: GemmaInferenceService,
    val modelManager: GemmaModelManager,
    val speechRecognizer: SpeechRecognizerManager,
    val ttsManager: TextToSpeechManager
) : ViewModel() {

    private val initialConversationId: Long? = savedStateHandle.get<Long>("conversationId")
    private val initialAgentId: Long? = savedStateHandle.get<Long>("agentId")

    private val _uiState = MutableStateFlow(ChatUiState(conversationId = initialConversationId))
    val uiState: StateFlow<ChatUiState> = _uiState

    val messages: StateFlow<List<MessageEntity>> = MutableStateFlow(emptyList<MessageEntity>())
        .also { flow ->
            viewModelScope.launch {
                _uiState.collect { state ->
                    state.conversationId?.let { id ->
                        repository.getMessages(id).collect { msgs ->
                            (flow as MutableStateFlow).value = msgs
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private var inferenceJob: Job? = null

    init {
        viewModelScope.launch { modelManager.loadModel() }
        ttsManager.initialize()

        viewModelScope.launch {
            speechRecognizer.finalResults.collect { text ->
                if (_uiState.value.isVoiceMode) sendMessage(text)
            }
        }

        // Load agent from either agentId (new chat) or existing conversation's agentId
        viewModelScope.launch {
            val agentId = initialAgentId ?: run {
                initialConversationId?.let { convId ->
                    repository.getConversationById(convId)?.agentId
                }
            }
            if (agentId != null) {
                val agent = repository.getAgentById(agentId)
                _uiState.value = _uiState.value.copy(agent = agent)
            }
        }
    }

    fun sendMessage(text: String, imageBitmap: Bitmap? = null) {
        if (text.isBlank() && imageBitmap == null) return

        viewModelScope.launch {
            var convId = _uiState.value.conversationId
            val agent = _uiState.value.agent

            if (convId == null) {
                // Create conversation linked to agent, then show greeting if present
                convId = repository.createConversation(text.take(50), agentId = agent?.id)
                _uiState.value = _uiState.value.copy(conversationId = convId)

                // Add agent greeting as first AI message
                val greeting = agent?.greeting
                if (!greeting.isNullOrBlank()) {
                    repository.addMessage(
                        conversationId = convId,
                        role = "AI",
                        content = greeting
                    )
                }
            }

            repository.addMessage(
                conversationId = convId,
                role = "USER",
                content = text,
                imageUri = _uiState.value.attachedImageUri?.toString()
            )

            _uiState.value = _uiState.value.copy(
                attachedImageUri = null,
                isGenerating = true,
                streamingResponse = "",
                error = null
            )

            val history = repository.getRecentMessages(convId)
                .reversed()
                .dropLast(1)
                .map { it.role to it.content }

            val responseBuilder = StringBuilder()
            inferenceJob = viewModelScope.launch {
                try {
                    inferenceService.generateResponse(
                        userMessage = text,
                        conversationHistory = history,
                        image = imageBitmap,
                        agentSystemPrompt = agent?.systemPrompt
                            ?: "You are a helpful university tutor.",
                        style = agent?.style ?: "socratic"
                    ).collect { token ->
                        responseBuilder.append(token)
                        _uiState.value = _uiState.value.copy(
                            streamingResponse = responseBuilder.toString()
                        )
                    }

                    val fullResponse = responseBuilder.toString()
                    repository.addMessage(conversationId = convId, role = "AI", content = fullResponse)

                    _uiState.value = _uiState.value.copy(isGenerating = false, streamingResponse = "")

                    if (_uiState.value.isVoiceMode) {
                        ttsManager.speak(fullResponse)
                        speechRecognizer.startListening()
                    }
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        error = e.message ?: "Inference failed"
                    )
                }
            }
        }
    }

    fun setConversationId(id: Long) {
        if (_uiState.value.conversationId != id) {
            _uiState.value = _uiState.value.copy(conversationId = id)
            // Load agent from conversation
            viewModelScope.launch {
                val agentId = repository.getConversationById(id)?.agentId
                if (agentId != null) {
                    val agent = repository.getAgentById(agentId)
                    _uiState.value = _uiState.value.copy(agent = agent)
                }
            }
        }
    }

    fun attachImage(uri: Uri) {
        _uiState.value = _uiState.value.copy(attachedImageUri = uri)
    }

    fun removeAttachedImage() {
        _uiState.value = _uiState.value.copy(attachedImageUri = null)
    }

    fun toggleVoiceMode() {
        val isVoice = !_uiState.value.isVoiceMode
        _uiState.value = _uiState.value.copy(isVoiceMode = isVoice)
        if (isVoice) speechRecognizer.startListening()
        else { speechRecognizer.stopListening(); ttsManager.stop() }
    }

    fun dismissError() { _uiState.value = _uiState.value.copy(error = null) }

    override fun onCleared() {
        inferenceJob?.cancel()
        speechRecognizer.release()
        ttsManager.release()
        super.onCleared()
    }
}
```

- [ ] **5.2** Build verification

```bash
./gradlew :app:compileDebugKotlin 2>&1 | tail -20
```

- [ ] **5.3** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt
git commit -m "feat: ChatViewModel loads agent by agentId, uses agent systemPrompt/style/greeting"
```

---

## Task 6: AgentsScreen + AgentsViewModel

**Files involved:**
- CREATE: `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsViewModel.kt`
- CREATE: `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsScreen.kt`
- DELETE: `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsScreen.kt`
- DELETE: `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsViewModel.kt`

### Steps

- [ ] **6.1** Create `AgentsViewModel.kt`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsViewModel.kt
package com.meticha.jetpackboilerplate.feature.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AgentsUiState(
    val presetAgents: List<AgentEntity> = emptyList(),
    val myAgents: List<AgentEntity> = emptyList()
)

@HiltViewModel
class AgentsViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    val uiState: StateFlow<AgentsUiState> = repository.getAllAgents()
        .map { agents ->
            AgentsUiState(
                presetAgents = agents.filter { it.isPreset },
                myAgents = agents.filter { !it.isPreset }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AgentsUiState())

    fun deleteAgent(id: Long) {
        viewModelScope.launch { repository.deleteAgent(id) }
    }
}
```

- [ ] **6.2** Create `AgentsScreen.kt`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsScreen.kt
package com.meticha.jetpackboilerplate.feature.agents

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AgentsScreen(
    onNavigateToChat: (agentId: Long) -> Unit,
    onNavigateToCreateAgent: () -> Unit,
    viewModel: AgentsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var agentToDelete by remember { mutableStateOf<AgentEntity?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("AI Agents") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToCreateAgent) {
                Icon(Icons.Default.Add, contentDescription = "Create agent")
            }
        }
    ) { padding ->
        if (uiState.presetAgents.isEmpty() && uiState.myAgents.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.School,
                        contentDescription = null,
                        modifier = Modifier.padding(bottom = 16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "No agents yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Tap + to create your first AI agent",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(padding)
            ) {
                if (uiState.presetAgents.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        SectionHeader("PRESET AGENTS")
                    }
                    items(uiState.presetAgents, key = { it.id }) { agent ->
                        AgentCard(
                            agent = agent,
                            onClick = { onNavigateToChat(agent.id) },
                            onLongClick = null // Presets cannot be deleted
                        )
                    }
                }

                if (uiState.myAgents.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        SectionHeader("MY AGENTS")
                    }
                    items(uiState.myAgents, key = { it.id }) { agent ->
                        AgentCard(
                            agent = agent,
                            onClick = { onNavigateToChat(agent.id) },
                            onLongClick = { agentToDelete = agent }
                        )
                    }
                }
            }
        }
    }

    agentToDelete?.let { agent ->
        AlertDialog(
            onDismissRequest = { agentToDelete = null },
            title = { Text("Delete Agent") },
            text = { Text("Delete \"${agent.name}\"? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAgent(agent.id)
                    agentToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { agentToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AgentCard(
    agent: AgentEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    val containerColor = agent.color?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = agent.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
```

- [ ] **6.3** Delete old topics files

```bash
rm app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsScreen.kt
rm app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsViewModel.kt
rmdir app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/ 2>/dev/null || true
```

- [ ] **6.4** Build verification

```bash
./gradlew :app:compileDebugKotlin 2>&1 | tail -20
```

- [ ] **6.5** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsViewModel.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/AgentsScreen.kt
git rm app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsScreen.kt
git rm app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsViewModel.kt
git commit -m "feat: add AgentsScreen + AgentsViewModel replacing TopicsScreen"
```

---

## Task 7: CreateAgentScreen + CreateAgentViewModel

**Files involved:**
- CREATE: `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentViewModel.kt`
- CREATE: `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentScreen.kt`

### Steps

- [ ] **7.1** Create `CreateAgentViewModel.kt`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentViewModel.kt
package com.meticha.jetpackboilerplate.feature.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateAgentUiState(
    val name: String = "",
    val icon: String = "School",
    val color: Long? = null,
    val style: String = "socratic",
    val isAdvancedMode: Boolean = false,
    // Simple mode fields
    val expertise: String = "",
    val language: String = "English",
    val extraInstructions: String = "",
    // Advanced mode field
    val systemPrompt: String = "",
    val greeting: String = "",
    val isSaving: Boolean = false,
    val savedAgentId: Long? = null,
    val error: String? = null
) {
    val generatedSystemPrompt: String
        get() = buildString {
            if (expertise.isNotBlank()) append("You are an expert tutor in $expertise. ")
            append("Respond in $language. ")
            if (extraInstructions.isNotBlank()) append(extraInstructions)
        }.trim()

    val effectiveSystemPrompt: String
        get() = if (isAdvancedMode) systemPrompt else generatedSystemPrompt

    val canCreate: Boolean
        get() = name.isNotBlank() && effectiveSystemPrompt.isNotBlank()
}

@HiltViewModel
class CreateAgentViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateAgentUiState())
    val uiState: StateFlow<CreateAgentUiState> = _uiState

    fun setName(value: String) { _uiState.value = _uiState.value.copy(name = value) }
    fun setIcon(value: String) { _uiState.value = _uiState.value.copy(icon = value) }
    fun setColor(value: Long?) { _uiState.value = _uiState.value.copy(color = value) }
    fun setStyle(value: String) { _uiState.value = _uiState.value.copy(style = value) }
    fun setAdvancedMode(value: Boolean) { _uiState.value = _uiState.value.copy(isAdvancedMode = value) }
    fun setExpertise(value: String) { _uiState.value = _uiState.value.copy(expertise = value) }
    fun setLanguage(value: String) { _uiState.value = _uiState.value.copy(language = value) }
    fun setExtraInstructions(value: String) { _uiState.value = _uiState.value.copy(extraInstructions = value) }
    fun setSystemPrompt(value: String) { _uiState.value = _uiState.value.copy(systemPrompt = value) }
    fun setGreeting(value: String) { _uiState.value = _uiState.value.copy(greeting = value) }
    fun dismissError() { _uiState.value = _uiState.value.copy(error = null) }

    fun createAgent() {
        val state = _uiState.value
        if (!state.canCreate) return

        _uiState.value = state.copy(isSaving = true)
        viewModelScope.launch {
            try {
                val id = repository.createAgent(
                    name = state.name.trim(),
                    icon = state.icon,
                    color = state.color,
                    systemPrompt = state.effectiveSystemPrompt,
                    greeting = state.greeting.trim().ifBlank { null },
                    style = state.style
                )
                _uiState.value = _uiState.value.copy(isSaving = false, savedAgentId = id)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = e.message ?: "Failed to create agent"
                )
            }
        }
    }
}
```

- [ ] **7.2** Create `CreateAgentScreen.kt`

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentScreen.kt
package com.meticha.jetpackboilerplate.feature.agents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

private val STYLE_OPTIONS = listOf(
    "socratic" to "Socratic",
    "direct" to "Direct",
    "stepbystep" to "Step-by-step"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAgentScreen(
    onNavigateBack: () -> Unit,
    onAgentCreated: (agentId: Long) -> Unit,
    viewModel: CreateAgentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // Navigate away after successful save
    LaunchedEffect(uiState.savedAgentId) {
        uiState.savedAgentId?.let { id -> onAgentCreated(id) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Agent") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // --- Name ---
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::setName,
                label = { Text("Agent name") },
                placeholder = { Text("e.g., Biology Tutor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // --- Style selector ---
            Text("Response style", style = MaterialTheme.typography.labelLarge)
            Column(modifier = Modifier.selectableGroup()) {
                STYLE_OPTIONS.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = uiState.style == value,
                                onClick = { viewModel.setStyle(value) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.style == value,
                            onClick = null
                        )
                        Text(
                            text = label,
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // --- Simple / Advanced toggle ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Advanced mode", style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = uiState.isAdvancedMode,
                    onCheckedChange = viewModel::setAdvancedMode
                )
            }

            if (!uiState.isAdvancedMode) {
                // Simple mode
                OutlinedTextField(
                    value = uiState.expertise,
                    onValueChange = viewModel::setExpertise,
                    label = { Text("Expertise") },
                    placeholder = { Text("e.g., Organic Chemistry") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.language,
                    onValueChange = viewModel::setLanguage,
                    label = { Text("Language") },
                    placeholder = { Text("e.g., English") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.extraInstructions,
                    onValueChange = viewModel::setExtraInstructions,
                    label = { Text("Extra instructions (optional)") },
                    placeholder = { Text("e.g., Always use real-world examples.") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.generatedSystemPrompt.isNotBlank()) {
                    Text(
                        text = "Preview: ${uiState.generatedSystemPrompt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Advanced mode
                OutlinedTextField(
                    value = uiState.systemPrompt,
                    onValueChange = viewModel::setSystemPrompt,
                    label = { Text("System prompt") },
                    placeholder = { Text("You are an expert tutor in...") },
                    minLines = 5,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // --- Greeting ---
            OutlinedTextField(
                value = uiState.greeting,
                onValueChange = viewModel::setGreeting,
                label = { Text("Greeting (optional)") },
                placeholder = { Text("Hi! I'm your tutor. What would you like to learn?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // --- Create button ---
            Button(
                onClick = viewModel::createAgent,
                enabled = uiState.canCreate && !uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        strokeWidth = 2.dp
                    )
                }
                Text(if (uiState.isSaving) "Creating..." else "Create Agent")
            }

            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
```

- [ ] **7.3** Build verification

```bash
./gradlew :app:compileDebugKotlin 2>&1 | tail -20
```

- [ ] **7.4** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentViewModel.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentScreen.kt
git commit -m "feat: add CreateAgentScreen with simple/advanced modes and CreateAgentViewModel"
```

---

## Task 8: Update Navigation

**Files involved:**
- MODIFY: `app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt`

### Steps

- [ ] **8.1** Rewrite `AppNavigation.kt` — replace `TopicsRoute` → `AgentsRoute`, add `CreateAgentRoute`, add `agentId` to `ChatRoute`, wire up new screens

```kotlin
// app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt
package com.meticha.jetpackboilerplate.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.meticha.jetpackboilerplate.feature.agents.AgentsScreen
import com.meticha.jetpackboilerplate.feature.agents.CreateAgentScreen
import com.meticha.jetpackboilerplate.feature.chat.ChatScreen
import com.meticha.jetpackboilerplate.feature.history.HistoryScreen
import kotlinx.serialization.Serializable

@Serializable
data object AgentsRoute : NavKey

@Serializable
data object HistoryRoute : NavKey

@Serializable
data class ChatRoute(
    val conversationId: Long? = null,
    val agentId: Long? = null
) : NavKey

@Serializable
data object CreateAgentRoute : NavKey

private data class BottomNavItem(val label: String, val icon: ImageVector, val index: Int)

private val bottomNavItems = listOf(
    BottomNavItem("Agents", Icons.Default.School, 0),
    BottomNavItem("Chat", Icons.Default.Chat, 1),
    BottomNavItem("History", Icons.Default.History, 2)
)

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(AgentsRoute)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item.index,
                        onClick = {
                            selectedTab = item.index
                            while (backStack.size > 1) { backStack.removeLastOrNull() }
                            val route: NavKey = when (item.index) {
                                0 -> AgentsRoute
                                1 -> ChatRoute()
                                2 -> HistoryRoute
                                else -> AgentsRoute
                            }
                            if (backStack.lastOrNull() != route) {
                                backStack.removeLastOrNull()
                                backStack.add(route)
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavDisplay(
            modifier = Modifier.padding(padding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<AgentsRoute> {
                    AgentsScreen(
                        onNavigateToChat = { agentId ->
                            backStack.add(ChatRoute(agentId = agentId))
                            selectedTab = 1
                        },
                        onNavigateToCreateAgent = {
                            backStack.add(CreateAgentRoute)
                        }
                    )
                }
                entry<ChatRoute> { key ->
                    ChatScreen(
                        conversationId = key.conversationId,
                        agentId = key.agentId
                    )
                }
                entry<HistoryRoute> {
                    HistoryScreen(
                        onNavigateToChat = { conversationId ->
                            backStack.add(ChatRoute(conversationId = conversationId))
                            selectedTab = 1
                        },
                        onNewChat = { backStack.add(ChatRoute()); selectedTab = 1 }
                    )
                }
                entry<CreateAgentRoute> {
                    CreateAgentScreen(
                        onNavigateBack = { backStack.removeLastOrNull() },
                        onAgentCreated = { agentId ->
                            backStack.removeLastOrNull() // pop CreateAgentRoute
                            backStack.add(ChatRoute(agentId = agentId))
                            selectedTab = 1
                        }
                    )
                }
            }
        )
    }
}
```

- [ ] **8.2** Update `ChatScreen.kt` to accept `agentId` parameter and pass it to the ViewModel via `SavedStateHandle`

  The `ChatScreen` composable currently receives `conversationId: Long?`. We must also pass `agentId` so the ViewModel (which reads from `SavedStateHandle`) can find it. In Navigation 3, pass arguments through the route key directly — no changes are needed to `ChatScreen` signature beyond adding the parameter, because `ChatViewModel` reads from `SavedStateHandle` automatically when the ViewModel is scoped to the nav entry. However, `SavedStateHandle` in Navigation 3 with Hilt uses `@HiltViewModel` and reads from the `NavBackStackEntry`'s `arguments`. The cleanest pattern is to pass `agentId` as a `SavedStateHandle` key.

  Update `ChatScreen.kt` to accept and forward `agentId`:

```kotlin
// Modify only the top of ChatScreen.kt — the function signature and LaunchedEffect
// app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatScreen.kt
// (only the modified portion shown — executor must merge into full file)

@Composable
fun ChatScreen(
    conversationId: Long? = null,
    agentId: Long? = null,
    viewModel: ChatViewModel = hiltViewModel()
) {
    LaunchedEffect(conversationId) {
        conversationId?.let { viewModel.setConversationId(it) }
    }
    // agentId is loaded by ChatViewModel.init via SavedStateHandle — no additional call needed
    // ... rest of file unchanged
```

  **Note:** For `agentId` to be available in `SavedStateHandle` inside `ChatViewModel`, Navigation 3's `rememberViewModelStoreNavEntryDecorator` must supply it. Since `ChatRoute` is a data class with `agentId: Long?`, the field is part of the route key object — the ViewModel reads it via `savedStateHandle.get<Long>("agentId")`. This works transparently with `rememberViewModelStoreNavEntryDecorator`.

- [ ] **8.3** Build verification

```bash
./gradlew :app:compileDebugKotlin 2>&1 | tail -20
```

- [ ] **8.4** Git commit

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatScreen.kt
git commit -m "feat: update navigation — AgentsRoute, CreateAgentRoute, agentId in ChatRoute"
```

---

## Task 9: Integration Build + Test

**Files involved:** All modified files (full project build)

### Steps

- [ ] **9.1** Clean build

```bash
cd /path/to/jetpack-boilerplate
./gradlew clean :app:assembleDebug 2>&1 | tail -40
```

Expect: `BUILD SUCCESSFUL`

- [ ] **9.2** Run unit tests

```bash
./gradlew :app:testDebugUnitTest 2>&1 | tail -30
```

Expect: all tests pass, `ChatRepositoryTest` passes with new `AgentDao` mock.

- [ ] **9.3** Verify Room schema export file was generated

```bash
ls app/schemas/com.meticha.jetpackboilerplate.data.local.AppDatabase/
```

Expect: files `1.json` and `2.json` present (Room exports schema when `exportSchema = true`).

- [ ] **9.4** Verify APK size is reasonable

```bash
ls -lh app/build/outputs/apk/debug/app-debug.apk
```

- [ ] **9.5** Final git commit (if any remaining uncommitted changes)

```bash
git add -A
git status
git commit -m "feat: AI Agents feature — integration verified, clean build"
```

---

## Style Modifier Reference

| Style key | Applied modifier text |
|-----------|----------------------|
| `socratic` | "Guide the student with questions. Don't give direct answers immediately. Ask clarifying questions to help them think through the problem." |
| `direct` | "Give clear, concise answers. Be straightforward and efficient." |
| `stepbystep` | "Break down every answer into numbered steps. Show your reasoning at each step." |

## Navigation Flow Summary

```
AgentsScreen
  ├── tap agent card → ChatRoute(agentId = id)
  │     └── ChatViewModel.init loads agent → uses systemPrompt + greeting
  └── FAB "+" → CreateAgentRoute
        └── CreateAgentScreen
              └── onAgentCreated(id) → ChatRoute(agentId = id)

HistoryScreen
  └── tap conversation → ChatRoute(conversationId = id)
        └── ChatViewModel.setConversationId loads conversation.agentId
```
