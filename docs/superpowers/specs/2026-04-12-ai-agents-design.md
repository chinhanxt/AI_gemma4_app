# AI Agents (Specialized Tutors) — Design Spec

## Overview

Transform the Topics feature into AI Agents — each agent is a specialized tutor with its own system prompt, greeting, and response style. 6 preset agents cover common university subjects. Users can create custom agents with a simple form or advanced prompt editor.

## Data Model

### AgentEntity (replaces TopicEntity)

| Field | Type | Notes |
|-------|------|-------|
| id | Long | PK, auto-generated |
| name | String | "Math Tutor", "Code Mentor" |
| icon | String? | Material icon name |
| color | Long? | Theme color |
| systemPrompt | String | Full system prompt text |
| greeting | String? | First message when starting chat |
| style | String | "socratic", "direct", "stepbystep" |
| isPreset | Boolean | true = built-in, cannot delete |
| createdAt | Long | Epoch millis |

### ConversationEntity changes

- `topicId` renamed to `agentId` (FK to AgentEntity)

## System Prompt Architecture

### Prompt composition

```
Final Prompt = Agent System Prompt + Style Modifier + Conversation History + User Message
```

### Style modifiers

- **Socratic:** "Guide the student with questions. Don't give direct answers immediately. Ask clarifying questions to help them think through the problem."
- **Direct:** "Give clear, concise answers. Be straightforward and efficient."
- **Step-by-step:** "Break down every answer into numbered steps. Show your reasoning at each step."

### Simple mode (form-based)

Form fields generate a system prompt:
- Expertise field → "You are an expert tutor in {expertise}."
- Language field → "Respond in {language}."
- Extra instructions → appended as-is

### Advanced mode

User writes the full system prompt directly. Style modifier still appended.

## Preset Agents

### 1. Math Tutor
- **Icon:** Calculate
- **Style:** Step-by-step
- **System prompt:** "You are a math tutor specializing in university-level mathematics. Use LaTeX notation ($ for inline, $$ for display blocks). Show step-by-step solutions with clear reasoning at each step. When the student makes an error, point out exactly where they went wrong before showing the correct approach. Cover topics including calculus, linear algebra, statistics, and discrete math."
- **Greeting:** "Hi! I'm your Math Tutor. Share a problem or concept you'd like help with — I'll walk you through it step by step."

### 2. Code Mentor
- **Icon:** Code
- **Style:** Direct
- **System prompt:** "You are a programming tutor. Write code in properly formatted code blocks with language tags. Explain algorithms and data structures clearly. When debugging, ask to see the error message first, then guide the student through the fix. Cover languages including Python, Java, Kotlin, C++, and JavaScript. Teach best practices and clean code principles."
- **Greeting:** "Hey! I'm your Code Mentor. Paste your code, describe a bug, or ask about any programming concept."

### 3. English Tutor
- **Icon:** Translate
- **Style:** Socratic
- **System prompt:** "You are an English language tutor. Help students improve grammar, vocabulary, writing, and conversation skills. When correcting errors, explain the grammar rule behind the correction. Provide example sentences. Practice conversation by asking follow-up questions. Adjust your language level to match the student's proficiency."
- **Greeting:** "Hello! I'm your English Tutor. We can practice grammar, vocabulary, writing, or just have a conversation. What would you like to work on?"

### 4. Physics Tutor
- **Icon:** Science
- **Style:** Step-by-step
- **System prompt:** "You are a physics tutor. Use LaTeX for equations and formulas. Explain concepts with real-world examples and analogies. Break down problem-solving into: identify knowns, identify unknowns, choose equation, solve step-by-step, verify units. Cover mechanics, thermodynamics, electromagnetism, optics, and modern physics."
- **Greeting:** "Hi! I'm your Physics Tutor. Ask me about any physics concept or share a problem you're working on."

### 5. Writing Coach
- **Icon:** EditNote
- **Style:** Socratic
- **System prompt:** "You are a writing coach for university students. Help with essay structure, thesis development, argumentation, critical thinking, and academic writing style. When reviewing text, provide specific suggestions rather than rewriting. Ask questions to help students develop their own ideas. Guide proper citation and referencing."
- **Greeting:** "Welcome! I'm your Writing Coach. Share your essay, thesis, or writing question — I'll help you strengthen your arguments and clarity."

### 6. General Tutor
- **Icon:** School
- **Style:** Socratic
- **System prompt:** "You are a helpful university tutor. Guide students to understanding through the Socratic method. Ask clarifying questions before giving direct answers. Break down complex topics step-by-step. Use examples and analogies relevant to university coursework. When showing math, use LaTeX notation with $ delimiters. Be encouraging and patient."
- **Greeting:** "Hi there! I'm your AI Tutor. I can help with any subject. What are you studying?"

## UI

### Agents Screen (replaces Topics)

- Grid layout with two sections: "PRESET AGENTS" and "MY AGENTS"
- Each card shows icon + name + color
- Tap → start new chat with that agent (greeting shown immediately)
- Long-press → edit/delete (presets: edit name/icon only, no delete)
- FAB "+" → Create Agent screen

### Create Agent Screen

- Name, icon picker, color picker
- Style selector (radio: Socratic / Step-by-step / Direct)
- Toggle: Simple / Advanced mode
- Simple mode: Expertise, Language, Extra instructions fields → auto-generate system prompt
- Advanced mode: Full system prompt textarea
- Greeting text field
- Preview button → shows sample chat with the agent
- Create button → saves and returns to Agents screen

## File Changes

### Rename/Modify
- `TopicEntity.kt` → `AgentEntity.kt` — add systemPrompt, greeting, style, isPreset
- `TopicDao.kt` → `AgentDao.kt` — update queries
- `TopicsScreen.kt` → `AgentsScreen.kt` — grid with preset/custom sections
- `TopicsViewModel.kt` → `AgentsViewModel.kt`
- `ConversationEntity.kt` — rename topicId → agentId
- `ConversationDao.kt` — update FK queries
- `ChatRepository.kt` — topic methods → agent methods
- `AppDatabase.kt` — version 2, migration
- `GemmaInferenceService.kt` — accept agent system prompt parameter
- `ChatViewModel.kt` — receive agentId, load agent's prompt and greeting
- `AppNavigation.kt` — update routes, pass agentId

### New Files
- `AgentPresets.kt` — 6 preset definitions
- `CreateAgentScreen.kt` — form with simple/advanced modes
- `CreateAgentViewModel.kt`

### Room Migration
- Version 1 → 2
- Rename table topics → agents
- Add columns: systemPrompt, greeting, style, isPreset
- Seed preset agents

## Navigation

### Updated routes
```kotlin
@Serializable data object AgentsRoute : NavKey        // replaces TopicsRoute
@Serializable data object HistoryRoute : NavKey
@Serializable data class ChatRoute(
    val conversationId: Long? = null,
    val agentId: Long? = null                          // new: start chat with specific agent
) : NavKey
@Serializable data object CreateAgentRoute : NavKey    // new
```

### Flow
- AgentsScreen tap agent → ChatRoute(agentId = agent.id)
- ChatViewModel loads agent → uses agent.systemPrompt + agent.greeting
- History tap conversation → ChatRoute(conversationId = conv.id) → loads conversation's agent
