# AI Tutor App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an on-device AI tutor app for university students with chat, voice conversation, image input, LaTeX rendering, topic organization, and conversation history.

**Architecture:** Monolithic single-module MVVM with Hilt DI and Jetpack Navigation 3. All AI inference runs on-device via LiteRT-LM (Gemma 4 E2B IT). All data persisted locally with Room. Voice via Android native SpeechRecognizer + TTS.

**Tech Stack:** Kotlin, Jetpack Compose (alpha BOM), Material 3 Expressive, Hilt, Navigation 3, Room, LiteRT-LM (`com.google.ai.edge.litertlm:litertlm-android:0.9.0-alpha01`), Coil, KaTeX (bundled), Android SpeechRecognizer, Android TTS.

**Gemma 4 model:** Download `.litertlm` file from `https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm` (~2.58 GB). The LiteRT-LM `Engine` + `Conversation` API is used for inference with GPU backend support.

---

## File Map

### Files to Delete (boilerplate demo screens)
- `app/src/main/java/com/meticha/jetpackboilerplate/home/HomeScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/home/HomeViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/details/DetailScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/details/DetailScreenViewModel.kt`

### Files to Modify
- `app/build.gradle.kts` — add Room, LiteRT-LM, Coil, KSP Room compiler deps
- `gradle/libs.versions.toml` — add version catalog entries
- `app/src/main/AndroidManifest.xml` — add RECORD_AUDIO, CAMERA permissions
- `app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt` — replace with new routes
- `app/src/main/java/com/meticha/jetpackboilerplate/ui/theme/Color.kt` — tutor-themed colors
- `app/src/main/java/com/meticha/jetpackboilerplate/ui/theme/Theme.kt` — rename theme, update colors

### Files to Create
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/TopicEntity.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/ConversationEntity.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/MessageEntity.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/TopicDao.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/ConversationDao.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/MessageDao.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/di/AiModule.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaModelManager.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceService.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/voice/SpeechRecognizerManager.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/voice/TextToSpeechManager.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/history/HistoryScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/history/HistoryViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/MessageBubble.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/ImagePicker.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/VoiceButton.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/LatexRenderer.kt`
- `app/src/main/assets/katex/katex.min.js` — bundled KaTeX JS
- `app/src/main/assets/katex/katex.min.css` — bundled KaTeX CSS
- `app/src/main/assets/katex/render.html` — HTML template for LaTeX rendering
- `app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt`
- `app/src/test/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceServiceTest.kt`
- `app/src/androidTest/java/com/meticha/jetpackboilerplate/data/local/dao/DaoTest.kt`

---

## Task 1: Add Dependencies and Permissions

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Add version catalog entries**

Add to `gradle/libs.versions.toml`:

```toml
# In [versions] section, add after existing entries:
room = "2.7.1"
litertlm = "0.9.0-alpha01"
coil = "3.1.0"

# In [libraries] section, add:
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
litertlm-android = { group = "com.google.ai.edge.litertlm", name = "litertlm-android", version.ref = "litertlm" }
coil-compose = { group = "io.coil-kt.coil3", name = "coil-compose", version.ref = "coil" }
```

- [ ] **Step 2: Add dependencies to app build.gradle.kts**

Add to the `dependencies` block in `app/build.gradle.kts`:

```kotlin
// Room
implementation(libs.androidx.room.runtime)
implementation(libs.androidx.room.ktx)
ksp(libs.androidx.room.compiler)

// LiteRT-LM (Gemma 4 on-device)
implementation(libs.litertlm.android)

// Coil for image loading
implementation(libs.coil.compose)
```

Also add Room schema export config in the `android` block:

```kotlin
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

- [ ] **Step 3: Add permissions to AndroidManifest.xml**

Add before the `<application>` tag:

```xml
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
<uses-feature android:name="android.hardware.microphone" android:required="false" />
```

Add inside the `<application>` tag (GPU backend for LiteRT-LM):

```xml
<uses-native-library android:name="libOpenCL.so" android:required="false" />
```

- [ ] **Step 4: Sync and verify build compiles**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL (dependencies resolve, no compile errors)

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/AndroidManifest.xml
git commit -m "feat: add Room, LiteRT-LM, Coil dependencies and permissions"
```

---

## Task 2: Room Entities

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/TopicEntity.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/ConversationEntity.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/MessageEntity.kt`

- [ ] **Step 1: Create TopicEntity**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/TopicEntity.kt`:

```kotlin
package com.meticha.jetpackboilerplate.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String? = null,
    val color: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
```

- [ ] **Step 2: Create ConversationEntity**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/ConversationEntity.kt`:

```kotlin
package com.meticha.jetpackboilerplate.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("topicId")]
)
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topicId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val summary: String? = null
)
```

- [ ] **Step 3: Create MessageEntity**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/MessageEntity.kt`:

```kotlin
package com.meticha.jetpackboilerplate.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String, // "USER" or "AI"
    val content: String,
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
```

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/
git commit -m "feat: add Room entities for Topic, Conversation, Message"
```

---

## Task 3: Room DAOs

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/TopicDao.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/ConversationDao.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/MessageDao.kt`

- [ ] **Step 1: Create TopicDao**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/TopicDao.kt`:

```kotlin
package com.meticha.jetpackboilerplate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.meticha.jetpackboilerplate.data.local.entity.TopicEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY createdAt DESC")
    fun getAllTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics WHERE id = :id")
    suspend fun getTopicById(id: Long): TopicEntity?

    @Insert
    suspend fun insert(topic: TopicEntity): Long

    @Update
    suspend fun update(topic: TopicEntity)

    @Query("DELETE FROM topics WHERE id = :id")
    suspend fun deleteById(id: Long)
}
```

- [ ] **Step 2: Create ConversationDao**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/ConversationDao.kt`:

```kotlin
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

    @Query("SELECT * FROM conversations WHERE topicId = :topicId ORDER BY updatedAt DESC")
    fun getConversationsByTopic(topicId: Long): Flow<List<ConversationEntity>>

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

- [ ] **Step 3: Create MessageDao**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/MessageDao.kt`:

```kotlin
package com.meticha.jetpackboilerplate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(conversationId: Long, limit: Int = 10): List<MessageEntity>

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: Long)
}
```

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/
git commit -m "feat: add Room DAOs for Topic, Conversation, Message"
```

---

## Task 4: Room Database and Database Hilt Module

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt`

- [ ] **Step 1: Create AppDatabase**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt`:

```kotlin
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
```

- [ ] **Step 2: Create DatabaseModule**

Create `app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt`:

```kotlin
package com.meticha.jetpackboilerplate.di

import android.content.Context
import androidx.room.Room
import com.meticha.jetpackboilerplate.data.local.AppDatabase
import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.dao.TopicDao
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
        ).build()
    }

    @Provides
    fun provideTopicDao(db: AppDatabase): TopicDao = db.topicDao()

    @Provides
    fun provideConversationDao(db: AppDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMessageDao(db: AppDatabase): MessageDao = db.messageDao()
}
```

- [ ] **Step 3: Build to verify Room compiles**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL (Room annotation processor generates impl classes)

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt \
       app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt
git commit -m "feat: add Room database and Hilt DatabaseModule"
```

---

## Task 5: ChatRepository

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt`
- Create: `app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt`

- [ ] **Step 1: Write ChatRepository test**

Create `app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt`:

```kotlin
package com.meticha.jetpackboilerplate.data.repository

import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.dao.TopicDao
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
    private val topicDao: TopicDao = mock()

    @Before
    fun setup() {
        repository = ChatRepository(conversationDao, messageDao, topicDao)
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

- [ ] **Step 2: Add test dependencies to build.gradle.kts**

Add to `gradle/libs.versions.toml` under `[versions]`:

```toml
mockitoKotlin = "5.4.0"
coroutinesTest = "1.10.1"
```

Add to `[libraries]`:

```toml
mockito-kotlin = { group = "org.mockito.kotlin", name = "mockito-kotlin", version.ref = "mockitoKotlin" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutinesTest" }
```

Add to `app/build.gradle.kts` dependencies:

```kotlin
testImplementation(libs.mockito.kotlin)
testImplementation(libs.kotlinx.coroutines.test)
```

- [ ] **Step 3: Run test to verify it fails**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew test --tests "*.ChatRepositoryTest"`
Expected: FAIL — `ChatRepository` class does not exist yet

- [ ] **Step 4: Implement ChatRepository**

Create `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt`:

```kotlin
package com.meticha.jetpackboilerplate.data.repository

import com.meticha.jetpackboilerplate.data.local.dao.ConversationDao
import com.meticha.jetpackboilerplate.data.local.dao.MessageDao
import com.meticha.jetpackboilerplate.data.local.dao.TopicDao
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import com.meticha.jetpackboilerplate.data.local.entity.TopicEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val topicDao: TopicDao
) {
    // Conversations
    fun getAllConversations(): Flow<List<ConversationEntity>> =
        conversationDao.getAllConversations()

    fun getConversationsByTopic(topicId: Long): Flow<List<ConversationEntity>> =
        conversationDao.getConversationsByTopic(topicId)

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.searchConversations(query)

    suspend fun getConversationById(id: Long): ConversationEntity? =
        conversationDao.getConversationById(id)

    suspend fun createConversation(title: String, topicId: Long? = null): Long {
        return conversationDao.insert(
            ConversationEntity(title = title, topicId = topicId)
        )
    }

    suspend fun updateConversation(conversation: ConversationEntity) =
        conversationDao.update(conversation)

    suspend fun deleteConversation(id: Long) =
        conversationDao.deleteById(id)

    // Messages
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
        // Update conversation's updatedAt and summary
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

    // Topics
    fun getAllTopics(): Flow<List<TopicEntity>> = topicDao.getAllTopics()

    suspend fun createTopic(name: String, icon: String? = null, color: Long? = null): Long =
        topicDao.insert(TopicEntity(name = name, icon = icon, color = color))

    suspend fun updateTopic(topic: TopicEntity) = topicDao.update(topic)

    suspend fun deleteTopic(id: Long) = topicDao.deleteById(id)
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew test --tests "*.ChatRepositoryTest"`
Expected: PASS — all 3 tests green

- [ ] **Step 6: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts \
       app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt \
       app/src/test/java/com/meticha/jetpackboilerplate/data/repository/ChatRepositoryTest.kt
git commit -m "feat: add ChatRepository with unit tests"
```

---

## Task 6: Gemma 4 AI Integration (LiteRT-LM)

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaModelManager.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceService.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/di/AiModule.kt`

- [ ] **Step 1: Create GemmaModelManager**

Create `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaModelManager.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

sealed class ModelState {
    data object NotLoaded : ModelState()
    data class Loading(val progress: Float = 0f) : ModelState()
    data object Ready : ModelState()
    data class Error(val message: String) : ModelState()
}

@Singleton
class GemmaModelManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _modelState = MutableStateFlow<ModelState>(ModelState.NotLoaded)
    val modelState: StateFlow<ModelState> = _modelState

    private var engine: Engine? = null

    val isReady: Boolean get() = _modelState.value is ModelState.Ready

    suspend fun loadModel() = withContext(Dispatchers.IO) {
        if (_modelState.value is ModelState.Ready) return@withContext

        _modelState.value = ModelState.Loading()

        try {
            val modelPath = getModelPath()
            if (!File(modelPath).exists()) {
                _modelState.value = ModelState.Error(
                    "Model file not found. Please download gemma-4-E2B-it-litert-lm " +
                    "from HuggingFace (litert-community) and place it in: $modelPath"
                )
                return@withContext
            }

            val config = EngineConfig(
                modelPath = modelPath,
                backend = Backend.GPU()
            )

            engine = Engine(config).also { it.initialize() }
            _modelState.value = ModelState.Ready
        } catch (e: Exception) {
            _modelState.value = ModelState.Error("Failed to load model: ${e.message}")
        }
    }

    fun getEngine(): Engine? = engine

    fun release() {
        engine?.close()
        engine = null
        _modelState.value = ModelState.NotLoaded
    }

    private fun getModelPath(): String {
        val modelsDir = File(context.filesDir, "models")
        modelsDir.mkdirs()
        return File(modelsDir, "gemma-4-E2B-it-litert-lm").absolutePath
    }
}
```

- [ ] **Step 2: Create GemmaInferenceService**

Create `app/src/main/java/com/meticha/jetpackboilerplate/ai/GemmaInferenceService.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ai

import android.graphics.Bitmap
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
        private const val SYSTEM_PROMPT = """You are a helpful university tutor. Your role is to:
- Guide students to understanding through the Socratic method
- Ask clarifying questions before giving direct answers
- Break down complex topics step-by-step
- Use examples and analogies relevant to university coursework
- When showing math, use LaTeX notation with $ delimiters
- Be encouraging and patient"""

        private const val MAX_CONTEXT_MESSAGES = 10
    }

    fun generateResponse(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>, // (role, content)
        image: Bitmap? = null
    ): Flow<String> = flow {
        val engine = modelManager.getEngine()
            ?: throw IllegalStateException("Model not loaded")

        val prompt = buildPrompt(userMessage, conversationHistory)

        engine.createConversation().use { conversation ->
            // TODO: image support depends on LiteRT-LM vision API availability
            // For now, if image is provided, describe it in the prompt
            val fullPrompt = if (image != null) {
                "$prompt\n[An image was attached by the student]"
            } else {
                prompt
            }

            conversation.sendMessageAsync(fullPrompt).collect { token ->
                emit(token)
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun buildPrompt(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>
    ): String {
        val recentHistory = conversationHistory.takeLast(MAX_CONTEXT_MESSAGES)

        return buildString {
            appendLine(SYSTEM_PROMPT)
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

**Note:** LiteRT-LM's `Conversation.sendMessageAsync()` returns a Kotlin `Flow<String>` natively, so we collect and re-emit tokens. Image/vision support in LiteRT-LM may require additional API calls — check the latest docs at `https://ai.google.dev/edge/litert-lm/android` during implementation and update the image handling accordingly.

- [ ] **Step 3: Create AiModule**

Create `app/src/main/java/com/meticha/jetpackboilerplate/di/AiModule.kt`:

```kotlin
package com.meticha.jetpackboilerplate.di

import com.meticha.jetpackboilerplate.ai.GemmaInferenceService
import com.meticha.jetpackboilerplate.ai.GemmaModelManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {

    @Provides
    @Singleton
    fun provideGemmaInferenceService(
        modelManager: GemmaModelManager
    ): GemmaInferenceService = GemmaInferenceService(modelManager)
}
```

- [ ] **Step 4: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/ai/ \
       app/src/main/java/com/meticha/jetpackboilerplate/di/AiModule.kt
git commit -m "feat: add Gemma 4 AI integration via LiteRT-LM Engine"
```

---

## Task 7: Voice Managers

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/voice/SpeechRecognizerManager.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/voice/TextToSpeechManager.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt`

- [ ] **Step 1: Create SpeechRecognizerManager**

Create `app/src/main/java/com/meticha/jetpackboilerplate/voice/SpeechRecognizerManager.kt`:

```kotlin
package com.meticha.jetpackboilerplate.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed class SpeechState {
    data object Idle : SpeechState()
    data object Listening : SpeechState()
    data class PartialResult(val text: String) : SpeechState()
    data class FinalResult(val text: String) : SpeechState()
    data class Error(val message: String) : SpeechState()
}

@Singleton
class SpeechRecognizerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<SpeechState>(SpeechState.Idle)
    val state: StateFlow<SpeechState> = _state

    private val _finalResults = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val finalResults: SharedFlow<String> = _finalResults

    fun startListening() {
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer?.setRecognitionListener(createListener())
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        _state.value = SpeechState.Listening
        recognizer?.startListening(intent)
    }

    fun stopListening() {
        recognizer?.stopListening()
        _state.value = SpeechState.Idle
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
        _state.value = SpeechState.Idle
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = SpeechState.Listening
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                else -> "Recognition error: $error"
            }
            _state.value = SpeechState.Error(message)
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            if (text.isNotEmpty()) {
                _state.value = SpeechState.FinalResult(text)
                _finalResults.tryEmit(text)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            if (text.isNotEmpty()) {
                _state.value = SpeechState.PartialResult(text)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
```

- [ ] **Step 2: Create TextToSpeechManager**

Create `app/src/main/java/com/meticha/jetpackboilerplate/voice/TextToSpeechManager.kt`:

```kotlin
package com.meticha.jetpackboilerplate.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed class TtsState {
    data object Idle : TtsState()
    data object Speaking : TtsState()
    data object Initializing : TtsState()
    data class Error(val message: String) : TtsState()
}

@Singleton
class TextToSpeechManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var tts: TextToSpeech? = null

    private val _state = MutableStateFlow<TtsState>(TtsState.Idle)
    val state: StateFlow<TtsState> = _state

    private var isInitialized = false

    fun initialize() {
        if (isInitialized) return
        _state.value = TtsState.Initializing

        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = TtsState.Speaking
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = TtsState.Idle
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = TtsState.Error("TTS error")
                    }
                })
                isInitialized = true
                _state.value = TtsState.Idle
            } else {
                _state.value = TtsState.Error("TTS initialization failed")
            }
        }
    }

    fun speak(text: String) {
        if (!isInitialized) return
        // Strip LaTeX delimiters for speech
        val cleanText = text
            .replace(Regex("\\$\\$.*?\\$\\$", RegexOption.DOT_MATCHES_ALL), " math expression ")
            .replace(Regex("\\$.*?\\$"), " math expression ")
            .replace(Regex("\\\\\\[.*?\\\\]", RegexOption.DOT_MATCHES_ALL), " math expression ")
        tts?.speak(cleanText, TextToSpeech.QUEUE_ADD, null, "utterance_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
        _state.value = TtsState.Idle
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        _state.value = TtsState.Idle
    }
}
```

- [ ] **Step 3: Create VoiceModule**

Create `app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt`:

```kotlin
package com.meticha.jetpackboilerplate.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object VoiceModule
// SpeechRecognizerManager and TextToSpeechManager are @Singleton with @Inject constructor,
// so Hilt provides them automatically. This module exists for future voice-related bindings.
```

- [ ] **Step 4: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/voice/ \
       app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt
git commit -m "feat: add SpeechRecognizerManager and TextToSpeechManager"
```

---

## Task 8: UI Components — MessageBubble and LatexRenderer

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/LatexRenderer.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/MessageBubble.kt`
- Create: `app/src/main/assets/katex/render.html`

- [ ] **Step 1: Download KaTeX assets**

```bash
cd /home/anh/dev2026/android-dev2/jetpack-boilerplate
mkdir -p app/src/main/assets/katex
curl -L "https://cdn.jsdelivr.net/npm/katex@0.16.21/dist/katex.min.js" -o app/src/main/assets/katex/katex.min.js
curl -L "https://cdn.jsdelivr.net/npm/katex@0.16.21/dist/katex.min.css" -o app/src/main/assets/katex/katex.min.css
```

- [ ] **Step 2: Create render.html template**

Create `app/src/main/assets/katex/render.html`:

```html
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="stylesheet" href="katex.min.css">
    <script src="katex.min.js"></script>
    <style>
        body {
            margin: 0;
            padding: 8px;
            font-family: system-ui, sans-serif;
            font-size: 16px;
            line-height: 1.5;
            background: transparent;
            color: PLACEHOLDER_TEXT_COLOR;
        }
        .katex-display { margin: 8px 0; }
    </style>
</head>
<body>
    <div id="content"></div>
    <script>
        function renderContent(text, textColor) {
            document.body.style.color = textColor;
            const container = document.getElementById('content');
            container.innerHTML = '';

            // Split on LaTeX delimiters
            const parts = text.split(/(\$\$[\s\S]*?\$\$|\$[^$]+?\$|\\\[[\s\S]*?\\\])/g);

            parts.forEach(part => {
                if (part.match(/^\$\$([\s\S]*?)\$\$$/)) {
                    const math = part.slice(2, -2);
                    const span = document.createElement('div');
                    span.className = 'katex-display';
                    katex.render(math, span, { displayMode: true, throwOnError: false });
                    container.appendChild(span);
                } else if (part.match(/^\$([^$]+?)\$$/)) {
                    const math = part.slice(1, -1);
                    const span = document.createElement('span');
                    katex.render(math, span, { displayMode: false, throwOnError: false });
                    container.appendChild(span);
                } else if (part.match(/^\\\[([\s\S]*?)\\\]$/)) {
                    const math = part.slice(2, -2);
                    const span = document.createElement('div');
                    span.className = 'katex-display';
                    katex.render(math, span, { displayMode: true, throwOnError: false });
                    container.appendChild(span);
                } else if (part.trim()) {
                    const span = document.createElement('span');
                    span.textContent = part;
                    container.appendChild(span);
                }
            });
        }
    </script>
</body>
</html>
```

- [ ] **Step 3: Create LatexRenderer composable**

Create `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/LatexRenderer.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ui.components

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView

private val LATEX_PATTERN = Regex("\\$.*?\\$|\\$\\$[\\s\\S]*?\\$\\$|\\\\\\[[\\s\\S]*?\\\\]")

fun containsLatex(text: String): Boolean = LATEX_PATTERN.containsMatchIn(text)

@Composable
fun LatexRenderer(
    text: String,
    modifier: Modifier = Modifier
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val hexColor = String.format("#%06X", 0xFFFFFF and textColor.toArgb())

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                setBackgroundColor(0x00000000)
                webViewClient = WebViewClient()
                loadUrl("file:///android_asset/katex/render.html")
            }
        },
        update = { webView ->
            val escaped = text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
            webView.evaluateJavascript(
                "renderContent(\"$escaped\", \"$hexColor\")",
                null
            )
        }
    )
}
```

- [ ] **Step 4: Create MessageBubble composable**

Create `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/MessageBubble.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

@Composable
fun MessageBubble(
    content: String,
    isUser: Boolean,
    imageUri: String? = null,
    modifier: Modifier = Modifier
) {
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.8f).dp
    val bubbleColor = if (isUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isUser) 16.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 16.dp
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = bubbleShape,
            modifier = Modifier.widthIn(max = maxWidth)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Attached image",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .padding(bottom = 8.dp)
                    )
                }

                if (containsLatex(content)) {
                    LatexRenderer(
                        text = content,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp) // WebView needs explicit height
                    )
                } else {
                    Text(
                        text = content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
            }
        }
    }
}
```

- [ ] **Step 5: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/ui/components/LatexRenderer.kt \
       app/src/main/java/com/meticha/jetpackboilerplate/ui/components/MessageBubble.kt \
       app/src/main/assets/katex/
git commit -m "feat: add MessageBubble with LaTeX rendering via KaTeX WebView"
```

---

## Task 9: UI Components — ImagePicker and VoiceButton

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/ImagePicker.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/VoiceButton.kt`

- [ ] **Step 1: Create ImagePicker composable**

Create `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/ImagePicker.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import java.io.File

@Composable
fun ImagePicker(
    onImageSelected: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onImageSelected(it) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraUri?.let { onImageSelected(it) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraUri?.let { cameraLauncher.launch(it) }
        }
    }

    IconButton(onClick = { showMenu = true }, modifier = modifier) {
        Icon(Icons.Default.Image, contentDescription = "Attach image")
    }

    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
        DropdownMenuItem(
            text = { Text("Gallery") },
            leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
            onClick = {
                showMenu = false
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
        DropdownMenuItem(
            text = { Text("Camera") },
            leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
            onClick = {
                showMenu = false
                cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
            }
        )
    }
}
```

- [ ] **Step 2: Create VoiceButton composable**

Create `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/VoiceButton.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp

@Composable
fun VoiceButton(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isListening) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        label = "voiceButtonColor"
    )

    val pulseScale = if (isListening) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val scale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseScale"
        )
        scale
    } else {
        1f
    }

    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor
        ),
        modifier = modifier
            .size(48.dp)
            .scale(pulseScale)
    ) {
        Icon(
            imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
            contentDescription = if (isListening) "Stop listening" else "Start voice input"
        )
    }
}
```

- [ ] **Step 3: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/ui/components/ImagePicker.kt \
       app/src/main/java/com/meticha/jetpackboilerplate/ui/components/VoiceButton.kt
git commit -m "feat: add ImagePicker and VoiceButton UI components"
```

---

## Task 10: Chat Feature (Screen + ViewModel)

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatScreen.kt`

- [ ] **Step 1: Create ChatViewModel**

Create `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt`:

```kotlin
package com.meticha.jetpackboilerplate.feature.chat

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.ai.GemmaInferenceService
import com.meticha.jetpackboilerplate.ai.GemmaModelManager
import com.meticha.jetpackboilerplate.ai.ModelState
import com.meticha.jetpackboilerplate.data.local.entity.MessageEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import com.meticha.jetpackboilerplate.voice.SpeechRecognizerManager
import com.meticha.jetpackboilerplate.voice.SpeechState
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
        viewModelScope.launch {
            modelManager.loadModel()
        }
        ttsManager.initialize()

        // Listen for voice results in voice mode
        viewModelScope.launch {
            speechRecognizer.finalResults.collect { text ->
                if (_uiState.value.isVoiceMode) {
                    sendMessage(text)
                }
            }
        }
    }

    fun sendMessage(text: String, imageBitmap: Bitmap? = null) {
        if (text.isBlank() && imageBitmap == null) return

        viewModelScope.launch {
            // Create conversation if needed
            var convId = _uiState.value.conversationId
            if (convId == null) {
                convId = repository.createConversation(text.take(50))
                _uiState.value = _uiState.value.copy(conversationId = convId)
            }

            // Save user message
            repository.addMessage(
                conversationId = convId,
                role = "USER",
                content = text,
                imageUri = _uiState.value.attachedImageUri?.toString()
            )

            // Clear attached image
            _uiState.value = _uiState.value.copy(
                attachedImageUri = null,
                isGenerating = true,
                streamingResponse = "",
                error = null
            )

            // Build conversation history for context
            val history = repository.getRecentMessages(convId)
                .reversed() // oldest first
                .dropLast(1) // exclude the message we just added
                .map { it.role to it.content }

            // Generate AI response
            val responseBuilder = StringBuilder()
            inferenceJob = viewModelScope.launch {
                try {
                    inferenceService.generateResponse(text, history, imageBitmap)
                        .collect { token ->
                            responseBuilder.append(token)
                            _uiState.value = _uiState.value.copy(
                                streamingResponse = responseBuilder.toString()
                            )
                        }

                    // Save complete AI response
                    val fullResponse = responseBuilder.toString()
                    repository.addMessage(
                        conversationId = convId,
                        role = "AI",
                        content = fullResponse
                    )

                    _uiState.value = _uiState.value.copy(
                        isGenerating = false,
                        streamingResponse = ""
                    )

                    // Speak response in voice mode
                    if (_uiState.value.isVoiceMode) {
                        ttsManager.speak(fullResponse)
                        // Restart listening after TTS finishes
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

    fun attachImage(uri: Uri) {
        _uiState.value = _uiState.value.copy(attachedImageUri = uri)
    }

    fun removeAttachedImage() {
        _uiState.value = _uiState.value.copy(attachedImageUri = null)
    }

    fun toggleVoiceMode() {
        val isVoice = !_uiState.value.isVoiceMode
        _uiState.value = _uiState.value.copy(isVoiceMode = isVoice)
        if (isVoice) {
            speechRecognizer.startListening()
        } else {
            speechRecognizer.stopListening()
            ttsManager.stop()
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    override fun onCleared() {
        inferenceJob?.cancel()
        speechRecognizer.release()
        ttsManager.release()
        super.onCleared()
    }
}
```

- [ ] **Step 2: Create ChatScreen**

Create `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatScreen.kt`:

```kotlin
package com.meticha.jetpackboilerplate.feature.chat

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.meticha.jetpackboilerplate.ai.ModelState
import com.meticha.jetpackboilerplate.ui.components.ImagePicker
import com.meticha.jetpackboilerplate.ui.components.MessageBubble
import com.meticha.jetpackboilerplate.ui.components.VoiceButton
import com.meticha.jetpackboilerplate.voice.SpeechState

@Composable
fun ChatScreen(
    viewModel: ChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val modelState by viewModel.modelManager.modelState.collectAsState()
    val speechState by viewModel.speechRecognizer.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.toggleVoiceMode()
    }

    // Auto-scroll to bottom on new messages
    LaunchedEffect(messages.size, uiState.streamingResponse) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Show errors
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            // Model loading state
            if (modelState !is ModelState.Ready) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (modelState) {
                        is ModelState.Loading -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Text("Loading AI model...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is ModelState.Error -> {
                            Text(
                                (modelState as ModelState.Error).message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        else -> {}
                    }
                }
            }

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageBubble(
                        content = message.content,
                        isUser = message.role == "USER",
                        imageUri = message.imageUri
                    )
                }

                // Streaming response
                if (uiState.isGenerating && uiState.streamingResponse.isNotEmpty()) {
                    item {
                        MessageBubble(
                            content = uiState.streamingResponse,
                            isUser = false
                        )
                    }
                }
            }

            // Voice mode partial transcript
            if (uiState.isVoiceMode && speechState is SpeechState.PartialResult) {
                Text(
                    text = (speechState as SpeechState.PartialResult).text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Attached image preview
            if (uiState.attachedImageUri != null) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    AsyncImage(
                        model = uiState.attachedImageUri,
                        contentDescription = "Attached image",
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    IconButton(
                        onClick = { viewModel.removeAttachedImage() },
                        modifier = Modifier.align(Alignment.TopEnd).size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove image", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ImagePicker(onImageSelected = { viewModel.attachImage(it) })

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask your tutor...") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    enabled = modelState is ModelState.Ready && !uiState.isGenerating
                )

                VoiceButton(
                    isListening = uiState.isVoiceMode,
                    onClick = {
                        if (uiState.isVoiceMode) {
                            viewModel.toggleVoiceMode()
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && modelState is ModelState.Ready && !uiState.isGenerating
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }
}
```

- [ ] **Step 3: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/
git commit -m "feat: add ChatScreen and ChatViewModel with AI, voice, and image support"
```

---

## Task 11: Topics Feature

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsViewModel.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsScreen.kt`

- [ ] **Step 1: Create TopicsViewModel**

Create `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsViewModel.kt`:

```kotlin
package com.meticha.jetpackboilerplate.feature.topics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.data.local.entity.TopicEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TopicsViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    val topics: StateFlow<List<TopicEntity>> = repository.getAllTopics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createTopic(name: String, icon: String? = null, color: Long? = null) {
        viewModelScope.launch {
            repository.createTopic(name, icon, color)
        }
    }

    fun deleteTopic(id: Long) {
        viewModelScope.launch {
            repository.deleteTopic(id)
        }
    }
}
```

- [ ] **Step 2: Create TopicsScreen**

Create `app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/TopicsScreen.kt`:

```kotlin
package com.meticha.jetpackboilerplate.feature.topics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.meticha.jetpackboilerplate.data.local.entity.TopicEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicsScreen(
    onNavigateToChat: (Long?) -> Unit, // conversationId (null = new)
    onNavigateToChatWithTopic: (Long) -> Unit, // topicId to create new chat in
    viewModel: TopicsViewModel = hiltViewModel()
) {
    val topics by viewModel.topics.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("AI Tutor") })
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                FloatingActionButton(
                    onClick = { onNavigateToChat(null) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(Icons.Default.Chat, contentDescription = "New chat")
                }
                Spacer(Modifier.height(12.dp))
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New topic")
                }
            }
        }
    ) { padding ->
        if (topics.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.School,
                    contentDescription = null,
                    modifier = Modifier.padding(bottom = 16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "No topics yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Create a topic to organize your conversations",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(padding)
            ) {
                items(topics, key = { it.id }) { topic ->
                    TopicCard(
                        topic = topic,
                        onClick = { onNavigateToChatWithTopic(topic.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTopicDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                viewModel.createTopic(name)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun TopicCard(
    topic: TopicEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Text(
                topic.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CreateTopicDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Topic") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Topic name") },
                placeholder = { Text("e.g., Linear Algebra") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name) },
                enabled = name.isNotBlank()
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
```

- [ ] **Step 3: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/topics/
git commit -m "feat: add TopicsScreen with topic grid and create dialog"
```

---

## Task 12: History Feature

**Files:**
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/history/HistoryViewModel.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/history/HistoryScreen.kt`

- [ ] **Step 1: Create HistoryViewModel**

Create `app/src/main/java/com/meticha/jetpackboilerplate/feature/history/HistoryViewModel.kt`:

```kotlin
package com.meticha.jetpackboilerplate.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import com.meticha.jetpackboilerplate.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    @OptIn(ExperimentalCoroutinesApi::class)
    val conversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.getAllConversations()
            } else {
                repository.searchConversations(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            repository.deleteConversation(id)
        }
    }
}
```

- [ ] **Step 2: Create HistoryScreen**

Create `app/src/main/java/com/meticha/jetpackboilerplate/feature/history/HistoryScreen.kt`:

```kotlin
package com.meticha.jetpackboilerplate.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.meticha.jetpackboilerplate.data.local.entity.ConversationEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onNavigateToChat: (Long) -> Unit,
    onNewChat: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val conversations by viewModel.conversations.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("History") })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewChat,
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(Icons.Default.Chat, contentDescription = "New chat")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearch(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search conversations...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )

            if (conversations.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (searchQuery.isBlank()) "No conversations yet" else "No results found",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            } else {
                LazyColumn {
                    items(conversations, key = { it.id }) { conversation ->
                        ConversationItem(
                            conversation = conversation,
                            onClick = { onNavigateToChat(conversation.id) },
                            onDelete = { viewModel.deleteConversation(conversation.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationItem(
    conversation: ConversationEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = {
            Text(
                conversation.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                conversation.summary ?: "No messages yet",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall
            )
        },
        overlineContent = {
            Text(
                dateFormat.format(Date(conversation.updatedAt)),
                style = MaterialTheme.typography.labelSmall
            )
        },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete conversation",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    )
}
```

- [ ] **Step 3: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/history/
git commit -m "feat: add HistoryScreen with search and conversation list"
```

---

## Task 13: Navigation — Replace Boilerplate with App Routes

**Files:**
- Delete: `app/src/main/java/com/meticha/jetpackboilerplate/home/` (entire directory)
- Delete: `app/src/main/java/com/meticha/jetpackboilerplate/details/` (entire directory)
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt`

- [ ] **Step 1: Delete boilerplate demo screens**

```bash
rm -rf /home/anh/dev2026/android-dev2/jetpack-boilerplate/app/src/main/java/com/meticha/jetpackboilerplate/home/
rm -rf /home/anh/dev2026/android-dev2/jetpack-boilerplate/app/src/main/java/com/meticha/jetpackboilerplate/details/
```

- [ ] **Step 2: Replace AppNavigation.kt with new routes**

Replace the entire contents of `app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt`:

```kotlin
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
import com.meticha.jetpackboilerplate.feature.chat.ChatScreen
import com.meticha.jetpackboilerplate.feature.history.HistoryScreen
import com.meticha.jetpackboilerplate.feature.topics.TopicsScreen
import kotlinx.serialization.Serializable

// Route definitions
@Serializable
data object TopicsRoute : NavKey

@Serializable
data object HistoryRoute : NavKey

@Serializable
data class ChatRoute(val conversationId: Long? = null) : NavKey

// Bottom nav items
private data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val index: Int
)

private val bottomNavItems = listOf(
    BottomNavItem("Topics", Icons.Default.School, 0),
    BottomNavItem("Chat", Icons.Default.Chat, 1),
    BottomNavItem("History", Icons.Default.History, 2)
)

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(TopicsRoute)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item.index,
                        onClick = {
                            selectedTab = item.index
                            // Clear backstack and navigate to tab root
                            while (backStack.size > 1) {
                                backStack.removeLastOrNull()
                            }
                            val route: NavKey = when (item.index) {
                                0 -> TopicsRoute
                                1 -> ChatRoute()
                                2 -> HistoryRoute
                                else -> TopicsRoute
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
                entry<TopicsRoute> {
                    TopicsScreen(
                        onNavigateToChat = { conversationId ->
                            backStack.add(ChatRoute(conversationId))
                            selectedTab = 1
                        },
                        onNavigateToChatWithTopic = { topicId ->
                            // For now, just open a new chat
                            // TODO: pass topicId to ChatRoute when creating conversation
                            backStack.add(ChatRoute())
                            selectedTab = 1
                        }
                    )
                }
                entry<ChatRoute> {
                    ChatScreen()
                }
                entry<HistoryRoute> {
                    HistoryScreen(
                        onNavigateToChat = { conversationId ->
                            backStack.add(ChatRoute(conversationId))
                            selectedTab = 1
                        },
                        onNewChat = {
                            backStack.add(ChatRoute())
                            selectedTab = 1
                        }
                    )
                }
            }
        )
    }
}
```

- [ ] **Step 3: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "feat: replace boilerplate screens with Topics/Chat/History navigation"
```

---

## Task 14: Update Theme for Tutor App

**Files:**
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/ui/theme/Color.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/ui/theme/Theme.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/MainActivity.kt`

- [ ] **Step 1: Update Color.kt with tutor-themed colors**

Replace contents of `app/src/main/java/com/meticha/jetpackboilerplate/ui/theme/Color.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ui.theme

import androidx.compose.ui.graphics.Color

// Tutor app color palette — scholarly blue/teal
val Primary80 = Color(0xFFA0C4FF)
val PrimaryGrey80 = Color(0xFFB8C9E0)
val Secondary80 = Color(0xFF80CBC4)

val Primary40 = Color(0xFF1565C0)
val PrimaryGrey40 = Color(0xFF546E7A)
val Secondary40 = Color(0xFF00897B)
```

- [ ] **Step 2: Update Theme.kt — rename to AiTutorTheme**

Replace contents of `app/src/main/java/com/meticha/jetpackboilerplate/ui/theme/Theme.kt`:

```kotlin
package com.meticha.jetpackboilerplate.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Primary80,
    secondary = Secondary80,
    tertiary = PrimaryGrey80
)

private val LightColorScheme = lightColorScheme(
    primary = Primary40,
    secondary = Secondary40,
    tertiary = PrimaryGrey40
)

@Composable
fun AiTutorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
```

- [ ] **Step 3: Update MainActivity to use AiTutorTheme**

Replace `CallBudyTheme` with `AiTutorTheme` in `app/src/main/java/com/meticha/jetpackboilerplate/MainActivity.kt`:

```kotlin
package com.meticha.jetpackboilerplate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.meticha.jetpackboilerplate.navigation.AppNavigation
import com.meticha.jetpackboilerplate.ui.theme.AiTutorTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AiTutorTheme {
                AppNavigation()
            }
        }
    }
}
```

- [ ] **Step 4: Build to verify compilation**

Run: `cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/ui/theme/ \
       app/src/main/java/com/meticha/jetpackboilerplate/MainActivity.kt
git commit -m "feat: update theme to AiTutorTheme with scholarly color palette"
```

---

## Task 15: Integration Build and Smoke Test

**Files:** None (verification only)

- [ ] **Step 1: Full clean build**

```bash
cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew clean assembleDebug
```
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Run unit tests**

```bash
cd /home/anh/dev2026/android-dev2/jetpack-boilerplate && ./gradlew test
```
Expected: All tests pass

- [ ] **Step 3: Verify APK is produced**

```bash
ls -la /home/anh/dev2026/android-dev2/jetpack-boilerplate/app/build/outputs/apk/debug/
```
Expected: `app-debug.apk` exists

- [ ] **Step 4: Commit any remaining changes**

```bash
git status
# If any uncommitted files exist:
git add -A && git commit -m "chore: integration build verification"
```

---

## Summary

| Task | Description | Est. Steps |
|------|-------------|------------|
| 1 | Dependencies and permissions | 5 |
| 2 | Room entities | 4 |
| 3 | Room DAOs | 4 |
| 4 | Database + Hilt module | 4 |
| 5 | ChatRepository + tests | 6 |
| 6 | Gemma AI integration | 5 |
| 7 | Voice managers | 5 |
| 8 | MessageBubble + LatexRenderer | 6 |
| 9 | ImagePicker + VoiceButton | 4 |
| 10 | Chat feature (Screen + ViewModel) | 4 |
| 11 | Topics feature | 4 |
| 12 | History feature | 4 |
| 13 | Navigation (replace boilerplate) | 4 |
| 14 | Theme update | 5 |
| 15 | Integration build + smoke test | 4 |
| **Total** | | **68 steps** |
