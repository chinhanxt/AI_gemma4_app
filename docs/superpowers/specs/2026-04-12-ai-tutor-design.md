# AI Tutor App — Design Spec

## Overview

An AI-powered tutor and Q&A assistant for university/college students. General purpose — covers any subject. Runs entirely on-device using Gemma 4 E2B IT via Google AI Edge. All data stored locally with Room.

## Target Audience

University and college students who need an always-available, private, offline-capable tutor.

## Core Features

1. **Chat interface** — text-based Q&A with streamed AI responses
2. **Conversation history** — browse, search, and resume past sessions
3. **Topic organization** — group conversations by subject/topic
4. **Image input** — take a photo or pick from gallery, ask Gemma to explain (multimodal)
5. **LaTeX rendering** — math formulas rendered inline via KaTeX in WebView
6. **Real-time voice conversation** — speak to the tutor, hear responses via TTS

## Architecture

### Approach: Monolithic Single-Module

All code lives in the existing `app` module, organized by feature packages. MVVM pattern with Hilt dependency injection and Jetpack Navigation 3.

### Package Structure

```
com.meticha.jetpackboilerplate/
├── MyApplication.kt                 # @HiltAndroidApp
├── MainActivity.kt                  # Single activity, Compose host
├── navigation/
│   └── AppNavigation.kt             # Nav3 graph with all routes
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt           # Room database
│   │   ├── dao/
│   │   │   ├── ConversationDao.kt
│   │   │   └── MessageDao.kt
│   │   └── entity/
│   │       ├── ConversationEntity.kt
│   │       └── MessageEntity.kt
│   └── repository/
│       └── ChatRepository.kt        # Single source of truth for chat data
├── ai/
│   ├── GemmaModelManager.kt         # Load/manage Gemma via AI Edge
│   └── GemmaInferenceService.kt     # Run inference, stream responses
├── voice/
│   ├── SpeechRecognizer.kt          # Android SpeechRecognizer wrapper
│   └── TextToSpeechManager.kt       # Android TTS wrapper
├── feature/
│   ├── chat/
│   │   ├── ChatScreen.kt            # Main chat UI
│   │   └── ChatViewModel.kt         # Chat logic, streams AI responses
│   ├── history/
│   │   ├── HistoryScreen.kt         # List of past conversations
│   │   └── HistoryViewModel.kt
│   └── topics/
│       ├── TopicsScreen.kt          # Subject/topic organization
│       └── TopicsViewModel.kt
├── ui/
│   ├── components/
│   │   ├── MessageBubble.kt         # Chat bubble with LaTeX support
│   │   ├── ImagePicker.kt           # Camera/gallery image input
│   │   ├── VoiceButton.kt           # Push-to-talk / voice mode toggle
│   │   └── LatexRenderer.kt         # LaTeX math rendering
│   └── theme/
│       ├── Color.kt                 # (existing)
│       ├── Theme.kt                 # (existing)
│       └── Type.kt                  # (existing)
└── di/
    ├── DatabaseModule.kt            # Room provider
    ├── AiModule.kt                  # Gemma model provider
    └── VoiceModule.kt               # Speech/TTS providers
```

## Data Model

### Conversation

| Field     | Type    | Notes                              |
|-----------|---------|------------------------------------|
| id        | Long    | Primary key, auto-generated        |
| title     | String  | Display title                      |
| topicId   | Long?   | FK to Topic, nullable              |
| createdAt | Long    | Epoch millis                       |
| updatedAt | Long    | Epoch millis                       |
| summary   | String? | Auto-generated from first message  |

### Message

| Field          | Type   | Notes                         |
|----------------|--------|-------------------------------|
| id             | Long   | Primary key, auto-generated   |
| conversationId | Long   | FK to Conversation            |
| role           | String | "USER" or "AI"                |
| content        | String | Message text                  |
| imageUri       | String?| Local URI if image attached   |
| timestamp      | Long   | Epoch millis                  |

### Topic

| Field     | Type    | Notes                        |
|-----------|---------|------------------------------|
| id        | Long    | Primary key, auto-generated  |
| name      | String  | Display name                 |
| icon      | String? | Material icon name           |
| color     | Long?   | Theme color for the topic    |
| createdAt | Long    | Epoch millis                 |

### Relationships

- Conversation → Topic: many-to-one (optional)
- Conversation → Message: one-to-many

## AI Integration

### Model: Gemma 4 E2B IT via Google AI Edge

**Lifecycle:**
- `GemmaModelManager` loads the model at app startup via AI Edge APIs
- Model held as a Hilt `@Singleton` — loaded once, reused across all screens
- Loading happens on a background coroutine with loading state shown to user

**Inference flow:**
1. User input (text and/or image) → `ChatViewModel`
2. `ChatViewModel` calls `GemmaInferenceService.generate(prompt, image?)`
3. Tokens streamed via `Flow<String>`
4. `ChatViewModel` collects tokens, updates UI incrementally
5. Final complete response saved to Room

**System prompt:**
- Positions Gemma as a university tutor
- Socratic approach: guides understanding rather than giving direct answers
- Explains step-by-step
- Conversation history included for continuity

**Context window management:**
- Last ~10 messages included in context (configurable)
- Older messages stored in Room but not sent to model
- Conversation summary prepended for longer sessions

**Model storage:**
- Downloaded on first launch (keeps APK small)
- Download progress UI shown on first run
- Stored in app's internal storage

## Voice Conversation

### Real-time voice mode

**Flow:**
```
User speaks → SpeechRecognizer (streaming) → Gemma inference → TTS speaks
```

**Implementation:**
- `SpeechRecognizer`: Android's built-in `android.speech.SpeechRecognizer` with continuous recognition
- `TextToSpeech`: Android's `android.speech.tts.TextToSpeech` engine
- Zero external dependencies for voice

**UX:**
- Mic button to enter/exit voice mode
- Voice mode shows: animated waveform, partial transcript, AI response text
- Continuous speech recognition (auto-detects silence)
- AI response displayed as text AND spoken via TTS
- TTS starts as soon as enough tokens are streamed (low latency)
- User can interrupt TTS by tapping or speaking again
- Seamless switch between text and voice mid-conversation

**Integration:**
- Voice messages transcribed and saved to Room as regular messages
- Voice conversations appear in history like text chats

## Image Input

- Camera/gallery button in chat input bar
- Uses Jetpack Compose `ActivityResultContracts`
- Image saved locally, `imageUri` stored in Message entity
- Image displayed in chat bubble alongside text
- Image passed to Gemma 4 multimodal inference with the text prompt
- Use case: photo of textbook page, math problem, diagram

## LaTeX Rendering

- WebView-based with KaTeX (bundled JS/CSS assets, no network needed)
- Detection: scan AI response for LaTeX delimiters (`$...$`, `$$...$$`, `\[...\]`)
- Mixed rendering: regular text as Compose `Text`, LaTeX blocks in inline WebView
- KaTeX assets bundled in the app for offline use

## Navigation

### Routes (Kotlin Serialization)

```kotlin
@Serializable object HomeRoute           // → TopicsScreen (landing page)
@Serializable object HistoryRoute        // → HistoryScreen
@Serializable data class ChatRoute(      // → ChatScreen
    val conversationId: Long? = null     // null = new conversation
)
```

### Screen flow

- **Topics (Home)** — landing page, browse subjects, start new chat in a topic
- **Chat** — text/voice conversation, image input, LaTeX rendering
- **History** — browse/search past conversations, filter by topic

### Bottom navigation bar (3 destinations)

1. Topics (home)
2. Chat (quick new chat or active conversation)
3. History (past conversations)

"New chat" FAB available on Topics and History screens.

## Dependencies

### Adding to existing boilerplate

| Dependency | Purpose |
|---|---|
| Google AI Edge SDK (exact artifact TBD — research during implementation; likely `com.google.ai.edge.litert` or newer Gemma-specific SDK) | Run Gemma 4 on-device |
| Room (`androidx.room:room-runtime`, `room-ktx`, `room-compiler`) | Local database |
| KaTeX (bundled JS/CSS assets) | LaTeX math rendering |
| Coil (`io.coil-kt:coil-compose`) | Image loading in chat bubbles |

### Not adding

- No Retrofit/OkHttp — everything on-device
- No Firebase — local only
- No third-party voice SDK — Android native SpeechRecognizer + TTS
- No external LaTeX library — KaTeX in WebView

## Permissions

| Permission | When requested |
|---|---|
| `RECORD_AUDIO` | First time user taps mic button |
| `CAMERA` | First time user taps camera option |
| Gallery | Photo picker on API 31+ (no permission needed) |

## Technical Constraints

- **minSdk 31** — photo picker available without permissions
- **compileSdk/targetSdk 36** — latest Android APIs
- **Gemma 4 E2B IT** — requires sufficient device RAM (check and warn user)
- **SNAPSHOT dependencies** — Navigation 3 Material uses `androidx.dev` snapshot repo
- **Alpha Compose BOM** — Material 3 Expressive features may have API changes
