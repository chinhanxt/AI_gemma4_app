# Voice Settings Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a dedicated settings flow for AI voice playback with an app-managed voice catalog, one bundled Vietnamese offline voice, system TTS fallback, and per-agent voice overrides.

**Architecture:** Extend the existing Room-backed app with a small voice domain: catalog metadata, installation state, app-level preferences, and agent-level overrides. Introduce a `VoicePlaybackCoordinator` and `SpeechEngine` abstraction so chat playback can resolve bundled or downloaded voices first and fall back to Android TTS when needed.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, Navigation 3, Room, DataStore Preferences, Hilt, coroutines, JUnit4, Mockito Kotlin, Compose UI test

---

## File Structure

### Modify

- `app/build.gradle.kts`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/AgentEntity.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/AgentDao.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/voice/TextToSpeechManager.kt`

### Create

- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/VoicePackInstallEntity.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/VoicePackInstallDao.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceCatalog.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceModels.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceCatalogRepository.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceSettingsRepository.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoicePackInstaller.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/SettingsScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsScreen.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsViewModel.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/VoicePackCard.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/voice/SpeechEngine.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/voice/SystemTtsSpeechEngine.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/voice/OfflineVoicePackSpeechEngine.kt`
- `app/src/main/java/com/meticha/jetpackboilerplate/voice/VoicePlaybackCoordinator.kt`
- `app/src/main/assets/voices/catalog.json`
- `app/src/main/assets/voices/vi/lan/sample.txt`
- `app/src/main/assets/voices/vi/lan/preview.wav`
- `app/src/test/java/com/meticha/jetpackboilerplate/voice/VoicePlaybackCoordinatorTest.kt`
- `app/src/test/java/com/meticha/jetpackboilerplate/data/voice/VoiceCatalogRepositoryTest.kt`
- `app/src/androidTest/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsScreenTest.kt`

## Task 1: Prepare persistence and dependencies

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/AgentEntity.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/AgentDao.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/entity/VoicePackInstallEntity.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/local/dao/VoicePackInstallDao.kt`

- [ ] **Step 1: Write the failing repository test for agent voice persistence**

```kotlin
@Test
fun createAgent_persistsVoiceOverrideField() = runTest {
    val agentDao = mock<AgentDao>()
    val repo = ChatRepository(
        conversationDao = mock(),
        messageDao = mock(),
        agentDao = agentDao,
        voicePackInstallDao = mock()
    )

    repo.createAgent(
        name = "Biology Tutor",
        systemPrompt = "Prompt",
        voiceOverrideId = "vi_lan"
    )

    verify(agentDao).insert(
        check {
            assertEquals("vi_lan", it.voiceOverrideId)
        }
    )
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.data.repository.ChatRepositoryTest.createAgent_persistsVoiceOverrideField"`

Expected: FAIL because `voicePackInstallDao` and `voiceOverrideId` do not exist yet.

- [ ] **Step 3: Add minimal storage code**

```kotlin
@Entity(tableName = "voice_pack_installs")
data class VoicePackInstallEntity(
    @PrimaryKey val voiceId: String,
    val installedVersion: Int? = null,
    val installedPath: String? = null,
    val state: String,
    val progressPercent: Int = 0,
    val lastError: String? = null
)
```

```kotlin
@Entity(tableName = "agents")
data class AgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String? = null,
    val color: Long? = null,
    val systemPrompt: String,
    val greeting: String? = null,
    val style: String = "socratic",
    val voiceOverrideId: String? = null,
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
```

```kotlin
@Dao
interface VoicePackInstallDao {
    @Query("SELECT * FROM voice_pack_installs")
    fun observeAll(): Flow<List<VoicePackInstallEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VoicePackInstallEntity)

    @Query("DELETE FROM voice_pack_installs WHERE voiceId = :voiceId")
    suspend fun deleteById(voiceId: String)
}
```

- [ ] **Step 4: Update Room schema and repository wiring**

```kotlin
@Database(
    entities = [
        AgentEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        VoicePackInstallEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun voicePackInstallDao(): VoicePackInstallDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE agents ADD COLUMN voiceOverrideId TEXT")
                db.execSQL(
                    \"\"\"
                    CREATE TABLE IF NOT EXISTS `voice_pack_installs` (
                        `voiceId` TEXT NOT NULL,
                        `installedVersion` INTEGER,
                        `installedPath` TEXT,
                        `state` TEXT NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `lastError` TEXT,
                        PRIMARY KEY(`voiceId`)
                    )
                    \"\"\".trimIndent()
                )
            }
        }
    }
}
```

```kotlin
suspend fun createAgent(
    name: String,
    icon: String? = null,
    color: Long? = null,
    systemPrompt: String,
    greeting: String? = null,
    style: String = "socratic",
    voiceOverrideId: String? = null
): Long = agentDao.insert(
    AgentEntity(
        name = name,
        icon = icon,
        color = color,
        systemPrompt = systemPrompt,
        greeting = greeting,
        style = style,
        voiceOverrideId = voiceOverrideId,
        isPreset = false
    )
)
```

- [ ] **Step 5: Run tests to verify persistence passes**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.data.repository.ChatRepositoryTest"`

Expected: PASS for repository tests, and Room compiles with version `3`.

- [ ] **Step 6: Commit**

```bash
git add app/build.gradle.kts app/src/main/java/com/meticha/jetpackboilerplate/data app/src/main/java/com/meticha/jetpackboilerplate/di/DatabaseModule.kt
git commit -m "feat: add voice pack persistence primitives"
```

## Task 2: Add voice domain, DataStore preferences, and installer skeleton

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceCatalog.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceModels.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceCatalogRepository.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoiceSettingsRepository.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/data/voice/VoicePackInstaller.kt`
- Create: `app/src/main/assets/voices/catalog.json`
- Create: `app/src/main/assets/voices/vi/lan/sample.txt`
- Create: `app/src/main/assets/voices/vi/lan/preview.wav`
- Test: `app/src/test/java/com/meticha/jetpackboilerplate/data/voice/VoiceCatalogRepositoryTest.kt`

- [ ] **Step 1: Write the failing catalog merge test**

```kotlin
@Test
fun catalogRepository_marksBundledAndInstalledVoices() = runTest {
    val repo = VoiceCatalogRepository(
        assetLoader = FakeVoiceCatalogLoader(
            voices = listOf(
                VoicePack(id = "vi_lan", displayName = "Lan", isBundled = true),
                VoicePack(id = "vi_minh", displayName = "Minh", isBundled = false)
            )
        ),
        installDao = FakeVoicePackInstallDao(
            installs = listOf(
                VoicePackInstallEntity(
                    voiceId = "vi_minh",
                    state = "Installed",
                    installedVersion = 1,
                    installedPath = "/files/voices/vi_minh"
                )
            )
        )
    )

    val voices = repo.observeVoiceCatalog().first()
    assertEquals("Bundled", voices.first { it.id == "vi_lan" }.installState.name)
    assertEquals("Installed", voices.first { it.id == "vi_minh" }.installState.name)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.data.voice.VoiceCatalogRepositoryTest"`

Expected: FAIL because the voice domain and repository do not exist.

- [ ] **Step 3: Add dependencies and core models**

```kotlin
dependencies {
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.androidx.arch.core.testing)
}
```

```kotlin
data class VoicePack(
    val id: String,
    val displayName: String,
    val languageCode: String,
    val regionCode: String? = null,
    val genderStyleLabel: String? = null,
    val description: String,
    val engineType: String,
    val version: Int,
    val sizeBytes: Long,
    val isBundled: Boolean,
    val sampleText: String? = null,
    val sampleAudioAsset: String? = null,
    val downloadUrl: String? = null,
    val checksum: String? = null
)

enum class VoicePackInstallState {
    NotInstalled, Bundled, Downloading, Installed, Failed
}
```

- [ ] **Step 4: Implement repositories and installer skeleton**

```kotlin
class VoiceSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val Context.dataStore by preferencesDataStore(name = "voice_settings")

    val settings: Flow<VoiceSettings> = context.dataStore.data.map { prefs ->
        VoiceSettings(
            defaultVoiceId = prefs[DEFAULT_VOICE_ID],
            fallbackToSystemTts = prefs[FALLBACK_TO_SYSTEM_TTS] ?: true
        )
    }

    suspend fun setDefaultVoice(voiceId: String?) {
        context.dataStore.edit { it[DEFAULT_VOICE_ID] = voiceId ?: "" }
    }
}
```

```kotlin
class VoicePackInstaller @Inject constructor(
    private val voicePackInstallDao: VoicePackInstallDao
) {
    suspend fun markBundled(voiceId: String) {
        voicePackInstallDao.upsert(
            VoicePackInstallEntity(
                voiceId = voiceId,
                state = VoicePackInstallState.Bundled.name
            )
        )
    }
}
```

```json
[
  {
    "id": "vi_lan",
    "displayName": "Lan",
    "languageCode": "vi",
    "regionCode": "VN",
    "genderStyleLabel": "Nu ro rang",
    "description": "Giong Viet ro, phu hop doc bai hoc",
    "engineType": "bundled_sample",
    "version": 1,
    "sizeBytes": 1048576,
    "isBundled": true,
    "sampleText": "Xin chao, minh se dong hanh cung ban trong buoi hoc nay.",
    "sampleAudioAsset": "voices/vi/lan/preview.wav"
  }
]
```

- [ ] **Step 5: Run tests to verify catalog logic passes**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.data.voice.VoiceCatalogRepositoryTest"`

Expected: PASS with bundled and installed states resolved correctly.

- [ ] **Step 6: Commit**

```bash
git add app/build.gradle.kts app/src/main/java/com/meticha/jetpackboilerplate/data/voice app/src/main/assets/voices app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt
git commit -m "feat: add voice catalog and settings repositories"
```

## Task 3: Introduce playback abstraction and fallback coordinator

**Files:**
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/voice/TextToSpeechManager.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/voice/SpeechEngine.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/voice/SystemTtsSpeechEngine.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/voice/OfflineVoicePackSpeechEngine.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/voice/VoicePlaybackCoordinator.kt`
- Test: `app/src/test/java/com/meticha/jetpackboilerplate/voice/VoicePlaybackCoordinatorTest.kt`

- [ ] **Step 1: Write the failing coordinator resolution test**

```kotlin
@Test
fun speak_prefersAgentOverrideThenFallsBackToSystemTts() = runTest {
    val offline = mock<SpeechEngine> {
        onBlocking { isVoiceAvailable("vi_agent") } doReturn false
    }
    val system = mock<SpeechEngine>()
    val coordinator = VoicePlaybackCoordinator(
        offlineEngine = offline,
        systemEngine = system,
        settingsRepository = FakeVoiceSettingsRepository(
            VoiceSettings(defaultVoiceId = "vi_default", fallbackToSystemTts = true)
        )
    )

    coordinator.speak(
        text = "Hello",
        agentVoiceOverrideId = "vi_agent"
    )

    verify(system).speak("Hello", "system")
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.voice.VoicePlaybackCoordinatorTest"`

Expected: FAIL because `VoicePlaybackCoordinator` and `SpeechEngine` do not exist.

- [ ] **Step 3: Add speech abstraction and minimal engines**

```kotlin
interface SpeechEngine {
    suspend fun isVoiceAvailable(voiceId: String): Boolean
    suspend fun speak(text: String, voiceId: String): Result<Unit>
    suspend fun preview(voiceId: String, sampleText: String?): Result<Unit>
    fun stop()
}
```

```kotlin
class SystemTtsSpeechEngine @Inject constructor(
    private val ttsManager: TextToSpeechManager
) : SpeechEngine {
    override suspend fun isVoiceAvailable(voiceId: String): Boolean = voiceId == "system"
    override suspend fun speak(text: String, voiceId: String): Result<Unit> = runCatching {
        ttsManager.speak(text)
    }
    override suspend fun preview(voiceId: String, sampleText: String?): Result<Unit> = runCatching {
        ttsManager.speak(sampleText ?: "Xin chao")
    }
    override fun stop() = ttsManager.stop()
}
```

- [ ] **Step 4: Implement coordinator and locale-friendly system TTS**

```kotlin
class VoicePlaybackCoordinator @Inject constructor(
    private val offlineEngine: OfflineVoicePackSpeechEngine,
    private val systemEngine: SystemTtsSpeechEngine,
    private val voiceSettingsRepository: VoiceSettingsRepository
) {
    suspend fun speak(text: String, agentVoiceOverrideId: String?) {
        val settings = voiceSettingsRepository.settings.first()
        val requestedVoice = agentVoiceOverrideId ?: settings.defaultVoiceId

        if (requestedVoice != null && offlineEngine.isVoiceAvailable(requestedVoice)) {
            offlineEngine.speak(text, requestedVoice).getOrThrow()
            return
        }

        if (settings.fallbackToSystemTts) {
            systemEngine.speak(text, "system").getOrThrow()
        }
    }
}
```

```kotlin
fun initialize(defaultLocale: Locale = Locale("vi", "VN")) {
    if (isInitialized) return
    _state.value = TtsState.Initializing
    tts = TextToSpeech(context) { status ->
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = defaultLocale
            ...
        }
    }
}
```

- [ ] **Step 5: Run unit tests**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.voice.VoicePlaybackCoordinatorTest"`

Expected: PASS for resolution order and fallback behavior.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/voice app/src/main/java/com/meticha/jetpackboilerplate/di/VoiceModule.kt
git commit -m "feat: add voice playback coordinator and speech engines"
```

## Task 4: Build settings and voice catalog UI

**Files:**
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/SettingsScreen.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsScreen.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsViewModel.kt`
- Create: `app/src/main/java/com/meticha/jetpackboilerplate/ui/components/VoicePackCard.kt`
- Test: `app/src/androidTest/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsScreenTest.kt`

- [ ] **Step 1: Write the failing Compose UI test**

```kotlin
@Test
fun voiceSettings_showsBundledVoiceAndFallbackSwitch() {
    composeRule.setContent {
        VoiceSettingsScreen(
            uiState = VoiceSettingsUiState(
                defaultVoiceName = "Lan",
                fallbackToSystem = true,
                voices = listOf(
                    VoicePackUiModel(
                        id = "vi_lan",
                        displayName = "Lan",
                        badges = listOf("Bundled", "Offline", "Vietnamese")
                    )
                )
            ),
            onBack = {},
            onToggleFallback = {},
            onSelectVoice = {},
            onDownloadVoice = {},
            onPreviewVoice = {},
            onDeleteVoice = {}
        )
    }

    composeRule.onNodeWithText("Lan").assertExists()
    composeRule.onNodeWithText("Use system voice when offline voice is unavailable").assertExists()
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.meticha.jetpackboilerplate.feature.settings.VoiceSettingsScreenTest`

Expected: FAIL because settings screens and `VoicePackUiModel` do not exist.

- [ ] **Step 3: Add navigation entry points and settings screens**

```kotlin
@Serializable
data object SettingsRoute : NavKey

@Serializable
data object VoiceSettingsRoute : NavKey
```

```kotlin
Scaffold(
    topBar = {
        TopAppBar(
            title = { Text("Gia sư AI") },
            actions = {
                IconButton(onClick = onNavigateToSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Cai dat")
                }
            }
        )
    }
)
```

```kotlin
@Composable
fun SettingsScreen(
    defaultVoiceName: String,
    onOpenVoiceSettings: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Cai dat") }) }
    ) { padding ->
        ListItem(
            headlineContent = { Text("Giong AI") },
            supportingContent = { Text(defaultVoiceName) },
            modifier = Modifier.clickable(onClick = onOpenVoiceSettings)
        )
    }
}
```

- [ ] **Step 4: Implement `VoiceSettingsViewModel` and `VoicePackCard`**

```kotlin
data class VoicePackUiModel(
    val id: String,
    val displayName: String,
    val description: String,
    val badges: List<String>,
    val statusLabel: String,
    val isSelected: Boolean,
    val canPreview: Boolean
)
```

```kotlin
@Composable
fun VoicePackCard(
    voice: VoicePackUiModel,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(voice.displayName, style = MaterialTheme.typography.titleMedium)
            Text(voice.description, style = MaterialTheme.typography.bodyMedium)
            Text(voice.statusLabel, style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onPreview, enabled = voice.canPreview) { Text("Nghe thu") }
                TextButton(onClick = onSelect) { Text(if (voice.isSelected) "Dang dung" else "Chon") }
            }
        }
    }
}
```

- [ ] **Step 5: Run UI test and screenshot sanity check**

Run: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.meticha.jetpackboilerplate.feature.settings.VoiceSettingsScreenTest`

Expected: PASS and the screen shows a default voice summary, fallback switch, and at least one voice card.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt app/src/main/java/com/meticha/jetpackboilerplate/feature/settings app/src/main/java/com/meticha/jetpackboilerplate/ui/components/VoicePackCard.kt app/src/androidTest/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsScreenTest.kt
git commit -m "feat: add settings and voice catalog screens"
```

## Task 5: Add per-agent voice override UI and persistence

**Files:**
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentViewModel.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/feature/agents/CreateAgentScreen.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt`

- [ ] **Step 1: Write the failing ViewModel test for loading voice override**

```kotlin
@Test
fun loadAgent_populatesVoiceOverride() = runTest {
    whenever(repository.getAgentById(7L)).thenReturn(
        AgentEntity(
            id = 7L,
            name = "Chem Tutor",
            systemPrompt = "Prompt",
            voiceOverrideId = "vi_lan"
        )
    )

    viewModel.loadAgent(7L)

    assertEquals("vi_lan", viewModel.uiState.value.selectedVoiceOverrideId)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.feature.agents.CreateAgentViewModelTest"`

Expected: FAIL because `selectedVoiceOverrideId` is not part of the UI state.

- [ ] **Step 3: Extend agent UI state and repository save path**

```kotlin
data class CreateAgentUiState(
    ...
    val selectedVoiceOverrideId: String? = null,
    val useDefaultVoice: Boolean = true,
    ...
)
```

```kotlin
fun setVoiceOverride(voiceId: String?) {
    _uiState.value = _uiState.value.copy(
        selectedVoiceOverrideId = voiceId,
        useDefaultVoice = voiceId == null
    )
}
```

```kotlin
repository.createAgent(
    name = state.name.trim(),
    icon = state.icon,
    color = state.color,
    systemPrompt = state.effectiveSystemPrompt,
    greeting = state.greeting.trim().ifBlank { null },
    style = state.style,
    voiceOverrideId = state.selectedVoiceOverrideId
)
```

- [ ] **Step 4: Add voice selector block to `CreateAgentScreen`**

```kotlin
Text("Giong noi", style = MaterialTheme.typography.labelLarge)
Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
) {
    Column {
        Text(if (uiState.useDefaultVoice) "Dung giong mac dinh cua app" else uiState.selectedVoiceOverrideId ?: "")
        TextButton(onClick = onOpenVoiceSettings) { Text("Doi giong") }
    }
    Switch(
        checked = !uiState.useDefaultVoice,
        onCheckedChange = { enabled ->
            viewModel.setVoiceOverride(if (enabled) uiState.selectedVoiceOverrideId ?: "vi_lan" else null)
        }
    )
}
```

- [ ] **Step 5: Run unit tests and a manual create/edit flow**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.feature.agents.CreateAgentViewModelTest"`

Expected: PASS, and manual testing confirms create/edit retains selected override voice.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/agents app/src/main/java/com/meticha/jetpackboilerplate/data/repository/ChatRepository.kt
git commit -m "feat: add per-agent voice override selection"
```

## Task 6: Integrate voice resolution into chat and preview/download actions

**Files:**
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsViewModel.kt`
- Modify: `app/src/main/java/com/meticha/jetpackboilerplate/voice/TextToSpeechManager.kt`
- Test: `app/src/test/java/com/meticha/jetpackboilerplate/voice/VoicePlaybackCoordinatorTest.kt`

- [ ] **Step 1: Write the failing chat integration test**

```kotlin
@Test
fun sendMessage_inVoiceMode_usesAgentVoiceOverrideDuringStreaming() = runTest {
    val coordinator = mock<VoicePlaybackCoordinator>()
    val viewModel = buildChatViewModel(
        playbackCoordinator = coordinator,
        initialAgent = AgentEntity(
            id = 42L,
            name = "Physics Tutor",
            systemPrompt = "Prompt",
            voiceOverrideId = "vi_lan"
        )
    )

    viewModel.toggleVoiceMode()
    viewModel.sendMessage("Explain momentum")
    advanceUntilIdle()

    verify(coordinator, atLeastOnce()).speak(any(), "vi_lan")
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.feature.chat.ChatViewModelTest"`

Expected: FAIL because `ChatViewModel` still talks directly to `TextToSpeechManager`.

- [ ] **Step 3: Replace direct TTS calls with coordinator calls**

```kotlin
class ChatViewModel @Inject constructor(
    ...
    val speechRecognizer: SpeechRecognizerManager,
    private val voicePlaybackCoordinator: VoicePlaybackCoordinator
) : ViewModel() {
    init {
        voicePlaybackCoordinator.initialize()
    }
}
```

```kotlin
if (_uiState.value.isVoiceMode) {
    sentenceBuffer.append(token)
    val text = sentenceBuffer.toString()
    val lastSentenceEnd = text.lastIndexOfAny(charArrayOf('.', '?', '!', '\n'))
    if (lastSentenceEnd >= 0) {
        val toSpeak = text.substring(0, lastSentenceEnd + 1)
        voicePlaybackCoordinator.speak(toSpeak, _uiState.value.agent?.voiceOverrideId)
        sentenceBuffer.clear()
        sentenceBuffer.append(text.substring(lastSentenceEnd + 1))
    }
}
```

- [ ] **Step 4: Wire download, preview, select, and delete actions in settings**

```kotlin
fun onDownloadVoice(voiceId: String) = viewModelScope.launch {
    voicePackInstaller.download(voiceId)
}

fun onPreviewVoice(voiceId: String) = viewModelScope.launch {
    voicePlaybackCoordinator.preview(voiceId)
}

fun onSelectVoice(voiceId: String) = viewModelScope.launch {
    voiceSettingsRepository.setDefaultVoice(voiceId)
}

fun onDeleteVoice(voiceId: String) = viewModelScope.launch {
    voicePackInstaller.delete(voiceId)
}
```

- [ ] **Step 5: Run targeted tests and manual regression**

Run: `./gradlew testDebugUnitTest --tests "com.meticha.jetpackboilerplate.voice.VoicePlaybackCoordinatorTest" --tests "com.meticha.jetpackboilerplate.feature.chat.ChatViewModelTest"`

Run: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.meticha.jetpackboilerplate.feature.settings.VoiceSettingsScreenTest`

Expected: PASS, with manual verification that:
- voice mode still streams spoken responses
- app default voice is respected
- tutor override supersedes app default
- fallback system TTS still works when requested pack is unavailable

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/meticha/jetpackboilerplate/feature/chat/ChatViewModel.kt app/src/main/java/com/meticha/jetpackboilerplate/feature/settings/VoiceSettingsViewModel.kt app/src/main/java/com/meticha/jetpackboilerplate/voice
git commit -m "feat: connect voice settings to chat playback"
```

## Task 7: Final verification, cleanup, and docs

**Files:**
- Modify: `docs/superpowers/specs/2026-04-16-voice-settings-design.md` only if implementation decisions diverge
- Modify: `README.md` if a new setup step or voice asset note is required

- [ ] **Step 1: Run full local verification**

Run: `./gradlew testDebugUnitTest`

Run: `./gradlew connectedDebugAndroidTest`

Run: `./gradlew assembleDebug`

Expected: PASS for unit tests, instrumented tests, and debug build.

- [ ] **Step 2: Manual QA checklist**

```text
1. Open Settings from the gear icon on Agents, Chat, and History.
2. Confirm Voice Settings shows the bundled Vietnamese voice as available immediately.
3. Toggle fallback off and on; restart app; confirm persistence.
4. Select a default voice and preview it.
5. Create a new tutor with Use app default enabled; confirm chat uses the app default voice.
6. Edit that tutor to use a specific voice override; confirm chat uses the tutor voice.
7. Delete a downloaded voice and confirm chat falls back to system TTS when enabled.
```

- [ ] **Step 3: Update docs only if implementation deviated**

```markdown
## Voice Settings

- Settings now includes an AI Voice screen.
- One Vietnamese voice is bundled for offline playback.
- Additional voices can be downloaded and managed in-app.
- Tutors can inherit the app default voice or use an override.
```

- [ ] **Step 4: Commit**

```bash
git add README.md docs/superpowers/specs/2026-04-16-voice-settings-design.md
git commit -m "docs: document voice settings behavior"
```

## Self-Review

- Spec coverage: covered dedicated settings route, voice catalog cards, bundled Vietnamese voice, app-wide default, per-agent override, fallback behavior, preview, persistence, and testing.
- Placeholder scan: no `TBD`, `TODO`, or unspecified “handle edge cases” steps remain.
- Type consistency: plan uses `voiceOverrideId`, `VoicePackInstallEntity`, `VoiceSettings`, `VoicePlaybackCoordinator`, and `SpeechEngine` consistently across storage, UI, and chat integration tasks.
