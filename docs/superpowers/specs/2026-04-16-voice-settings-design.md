# Voice Settings And Offline Voice Packs Design

## Goal

Add a dedicated settings experience for AI voice playback so users can:

- choose a default AI voice for the whole app
- download additional free voice packs for offline use
- preview voices before selecting them
- fall back to the current Android system TTS when an offline voice is unavailable
- override the default voice per AI tutor

The design should prioritize clear Vietnamese voices first, while keeping the data model and runtime architecture open to future languages.

## Product Direction

The most effective direction for the current codebase is a hybrid approach:

- the app owns a voice catalog and manages offline voice packs itself
- at least one Vietnamese voice ships inside the APK so offline playback works immediately
- additional voices are downloadable and stored in app-managed storage
- playback falls back to Android `TextToSpeech` when no suitable offline pack is installed or when an offline engine fails

This avoids locking the app into system voices, but also avoids a brittle launch where offline playback is unavailable until downloads succeed.

## Why This Direction

### Rejected: system TTS only

- Fastest to build, but does not satisfy the requirement for downloadable free Vietnamese voices that are ready for offline use
- Voice quality and availability depend on the device and installed TTS engine
- The app cannot offer a reliable in-app catalog experience

### Rejected: offline-only with no fallback

- Matches the offline goal, but creates a fragile first-run experience
- Failures in model download, storage, or engine initialization would break voice playback entirely
- Harder to ship safely in stages

### Recommended: app-managed offline voice packs plus fallback

- Supports a real downloadable offline voice library
- Keeps the product usable even when a voice pack is missing or broken
- Fits the existing `TextToSpeechManager` architecture with an adapter layer instead of a rewrite

## User Experience

### Entry Point

Add a new `Settings` screen accessible from a gear icon in the top app bar of the main app surfaces.

### Settings Structure

The `Settings` screen includes a `AI Voice` section with:

- current default voice summary
- entry point to a full `Voice Settings` screen

The `Voice Settings` screen includes:

- a summary card for the currently selected app-wide default voice
- a switch for `Use system voice when offline voice is unavailable`
- a catalog of voice cards

### Voice Card Layout

Each voice is shown as a rich card with:

- display name
- language and optional accent or region
- short description such as `Clear Vietnamese voice for learning`
- size information
- badges such as `Bundled`, `Downloaded`, `Vietnamese`, `Offline`
- status text
- actions based on state:
  - `Preview`
  - `Select`
  - `Download`
  - `Delete`

### Preview Behavior

Preview should work in this order:

- if the voice has a bundled sample audio clip, play that first
- otherwise synthesize a standard preview sentence using the target engine
- if neither is possible, disable preview and show a small inline explanation

### Selection Scope

Voice selection works at two levels:

- app default voice
- per-agent override

The app default applies everywhere unless a tutor overrides it.

### Agent Editing Flow

In the create and edit tutor screen, add a `Voice` field:

- default state: `Use app default`
- optional override: choose a specific voice
- if the chosen voice is not installed, the UI can either trigger a download or deep-link to `Voice Settings`

### Runtime Resolution Order

When the AI needs to speak:

1. resolve the tutor override if present
2. otherwise resolve the app default voice
3. if that voice pack is unavailable or invalid, use system TTS if fallback is enabled
4. if all options fail, do not speak and surface a lightweight error message

## Technical Design

### Existing Constraints

Current voice playback is controlled by [TextToSpeechManager.kt](/c:/Users/admin/Documents/VS/ai-tutor/app/src/main/java/com/meticha/jetpackboilerplate/voice/TextToSpeechManager.kt:1), which:

- uses Android `TextToSpeech`
- hard-codes `Locale.US`
- does not expose voice catalog, installed voices, or preferences

The app currently has no dedicated settings route in [AppNavigation.kt](/c:/Users/admin/Documents/VS/ai-tutor/app/src/main/java/com/meticha/jetpackboilerplate/navigation/AppNavigation.kt:1).

### New Core Concepts

#### Voice catalog

The app owns a catalog of available voices. The first version should load from app-managed metadata, not directly from a third-party service at runtime.

Each catalog item should include:

- `id`
- `displayName`
- `languageCode`
- `regionCode`
- `genderStyleLabel`
- `description`
- `engineType`
- `version`
- `sizeBytes`
- `isBundled`
- `sampleText`
- `sampleAudioAsset`
- `downloadUrl`
- `checksum`

This lets the product team swap or expand the source of free Vietnamese voices later without rewriting UI or settings storage.

#### Install state

Voice installation state should be explicit:

- `NotInstalled`
- `Bundled`
- `Downloading(progress)`
- `Installed`
- `Failed(message)`

#### Voice preferences

Store:

- app default voice id
- fallback-to-system toggle
- optional label for the selected system voice if exposed later

#### Per-agent override

Each agent can either:

- use app default
- use a specific voice id

## Data Model

### Domain models

`VoicePack`

- `id: String`
- `displayName: String`
- `languageCode: String`
- `regionCode: String?`
- `genderStyleLabel: String?`
- `description: String`
- `engineType: String`
- `version: Int`
- `sizeBytes: Long`
- `isBundled: Boolean`
- `sampleText: String?`
- `sampleAudioAsset: String?`
- `downloadUrl: String?`
- `checksum: String?`

`VoicePackInstall`

- `voiceId: String`
- `state: VoicePackInstallState`
- `installedPath: String?`
- `installedVersion: Int?`
- `lastError: String?`

`VoiceSettings`

- `defaultVoiceId: String?`
- `fallbackToSystemTts: Boolean`

`AgentVoiceOverride`

- `agentId: Long`
- `voiceId: String?`
- `useAppDefault: Boolean`

### Persistence

Use:

- `Room` for installed voice packs and per-agent overrides
- `DataStore` for app-wide settings such as default voice and fallback toggle
- app-private file storage for bundled and downloaded pack files

This split keeps preference reads lightweight while preserving queryable installation and override data.

## Architecture

### Recommended modules and responsibilities

`VoiceCatalogRepository`

- loads catalog metadata
- merges catalog metadata with install state
- exposes sorted voice list for UI

`VoicePackInstaller`

- downloads voice packs
- verifies checksum
- writes files to app storage
- reports progress and failure states
- deletes installed packs safely

`VoiceSettingsRepository`

- reads and writes app-wide voice preferences

`AgentVoiceRepository`

- reads and writes per-agent voice overrides

`VoicePlaybackCoordinator`

- resolves the effective voice for a tutor
- chooses offline engine or fallback engine
- owns preview playback entry points

### Speech engine abstraction

Introduce a small abstraction to avoid coupling the app to one voice backend:

`SpeechEngine`

- `isVoiceAvailable(voiceId: String): Boolean`
- `speak(text: String, voiceId: String): Result<Unit>`
- `preview(voiceId: String, sampleText: String?): Result<Unit>`
- `stop()`

Implementations:

- `SystemTtsSpeechEngine`
- `OfflineVoicePackSpeechEngine`

The coordinator decides which engine to use at runtime.

### Why not bind to a specific free voice source in the first spec

The user requirement is to choose the most effective path. For this phase, the most effective design is to:

- lock the product behavior and app architecture now
- keep the voice catalog app-managed
- defer the final source choice for Vietnamese offline voices to implementation research

This avoids writing the UI and data model around one provider that may fail on license, file size, Android compatibility, or quality.

The implementation plan should include a short evaluation step for free Vietnamese offline-capable voice sources before coding the engine integration.

## Navigation Changes

Add:

- `SettingsRoute`
- top app bar action for opening settings from main surfaces

Keep the current bottom navigation unchanged. Settings should not become a fourth tab because it is a utility surface rather than a primary workflow destination.

## UI States

The voice settings UI must handle:

- catalog loading
- empty state
- bundled ready state
- download in progress
- download failure
- active app default voice
- active per-agent override voice
- preview playing
- delete confirmation
- fallback enabled

## Error Handling

### Download failures

- leave the previously selected voice unchanged
- show per-card error state with retry action
- do not block the rest of the catalog

### Missing or corrupt pack

- mark the pack as unavailable
- if fallback is enabled, switch to system TTS automatically
- emit a non-blocking message to the user

### Preview failures

- stop preview cleanly
- show brief inline or snackbar feedback
- do not reset the user selection

## Performance And Size Guidance

The product goal is balanced quality versus app size:

- include one Vietnamese voice in the APK
- keep bundled assets as small as possible while preserving clarity
- download other voices on demand
- avoid eager background downloads in the first release

## Testing Strategy

### Unit tests

- effective voice resolution order
- fallback behavior
- catalog merge logic
- install state transitions
- override precedence

### Integration tests

- select bundled default voice and speak
- download a voice, preview it, select it, then restart app and verify persistence
- delete an installed voice and verify fallback behavior
- assign a tutor override and verify it supersedes app default

### UI tests

- settings navigation
- voice card actions and state labels
- fallback switch persistence
- override picker in create and edit tutor flows

## Rollout Plan

Phase 1:

- settings route
- app-managed voice catalog
- one bundled Vietnamese voice
- system TTS fallback
- app-wide default voice selection

Phase 2:

- downloadable voice packs
- preview improvements
- per-agent overrides

Phase 3:

- more languages
- richer metadata such as speaking style
- optional system voice picker if useful

## Open Decisions Explicitly Deferred To Implementation Research

- exact free Vietnamese offline voice source
- exact offline synthesis runtime and packaging format
- whether preview clips should be bundled for every voice or generated on demand

These are intentionally deferred because the product requirements are already stable, while the best source choice depends on practical evaluation.

## Success Criteria

This design is successful when:

- users can open a dedicated settings screen and see a clear list of voices
- the app can speak immediately offline with at least one bundled Vietnamese voice
- users can download and manage additional voices
- the app remains usable through system TTS fallback
- each tutor can optionally have its own voice without breaking the global default model
