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
