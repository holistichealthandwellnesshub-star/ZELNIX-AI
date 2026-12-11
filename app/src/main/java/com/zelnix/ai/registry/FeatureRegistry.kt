package com.zelnix.ai.registry

import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.domain.model.FeatureDefinition
import com.zelnix.ai.domain.model.FeatureGroup

/**
 * Complete registry of the 44 ZELNIX AI feature systems.
 *
 * Statuses reflect the real state after Phase 1. Only visual foundations are
 * built, so almost everything is PLANNED. Update a status only when the
 * feature genuinely works.
 */
object FeatureRegistry {

    val all: List<FeatureDefinition> = listOf(
        // A. Core interface and intelligence
        feature(1, "ZELNIX Main Dashboard", "Futuristic dashboard with greeting, status and feature cards.", FeatureGroup.CORE_INTELLIGENCE, 1, FeatureStatus.PARTIAL),
        feature(2, "Futuristic AI Orb", "Glowing orb with idle, listening, thinking, speaking, interrupted and error states.", FeatureGroup.CORE_INTELLIGENCE, 1, FeatureStatus.PARTIAL),
        feature(3, "Advanced AI Intelligence", "Context-aware reasoning, intent recognition and task planning.", FeatureGroup.CORE_INTELLIGENCE, 2),
        feature(4, "NEXORA Intelligence Core", "Intent engine, outcome graph, task routing and workflow planning.", FeatureGroup.CORE_INTELLIGENCE, 2),
        feature(5, "Multi-AI Provider System", "OpenAI and Gemini integration with model selection and fallback.", FeatureGroup.CORE_INTELLIGENCE, 2),
        feature(6, "AI Agent System", "Specialized agents, delegation, coordination and result consolidation.", FeatureGroup.CORE_INTELLIGENCE, 6),
        feature(7, "AI Mission Mode", "Missions with task breakdown, approval checkpoints and history.", FeatureGroup.CORE_INTELLIGENCE, 6),
        feature(8, "AI Personality and Character", "Friendly, professional, funny, serious, motivational, Jarvis-style and casual modes.", FeatureGroup.CORE_INTELLIGENCE, 4),

        // B. Voice and communication
        feature(9, "Advanced Voice Engine", "Speech-to-text, text-to-speech, interruption and voice state management.", FeatureGroup.VOICE_COMMUNICATION, 3),
        feature(10, "Voice Pack and Voice Identity", "ElevenLabs voices with Android TTS fallback.", FeatureGroup.VOICE_COMMUNICATION, 3),
        feature(11, "Wake Word System", "Hey ZELNIX and custom wake phrases with visible microphone status.", FeatureGroup.VOICE_COMMUNICATION, 3),
        feature(12, "Continuous Conversation", "Continuous voice sessions, barge-in and session recovery.", FeatureGroup.VOICE_COMMUNICATION, 3),
        feature(13, "AI Chat System", "Chat history, search, rename, delete, copy and regenerate.", FeatureGroup.VOICE_COMMUNICATION, 2),
        feature(14, "Language Intelligence", "Hindi, English and Hinglish with language detection and Language Lock.", FeatureGroup.VOICE_COMMUNICATION, 4),

        // C. Memory and personalization
        feature(15, "Advanced Memory System", "Conversation, personal, task, session, preference and project memory.", FeatureGroup.MEMORY_PERSONALIZATION, 4),
        feature(16, "Personalization and Preferences", "Custom instructions, response style and preferred language.", FeatureGroup.MEMORY_PERSONALIZATION, 4),
        feature(17, "Owner and Guest System", "Owner and guest modes with isolated sessions and data.", FeatureGroup.MEMORY_PERSONALIZATION, 4),

        // D. Android phone and automation
        feature(18, "Phone Control", "Open apps and system screens, contact lookup and call assistance.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(19, "Phone Unlock Integration", "Android authentication and biometric support. Never bypasses device security.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(20, "Automation Engine", "Command recognition, action registry, confirmations and history.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(21, "WhatsApp and Telegram Assistant", "Drafting, rewriting and translation. The user approves every send.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(22, "Live Screen Share", "MediaProjection with user consent and a visible notification.", FeatureGroup.PHONE_AUTOMATION, 9),
        feature(23, "Termux Agent", "Generate commands and scripts. Execution only with user approval.", FeatureGroup.PHONE_AUTOMATION, 9),
        feature(24, "App Permission Manager", "Permission status, explanations and troubleshooting.", FeatureGroup.PHONE_AUTOMATION, 3),
        feature(25, "Wake and Background Service Manager", "Foreground service, visible notification and recovery.", FeatureGroup.PHONE_AUTOMATION, 3),

        // E. Productivity and creation
        feature(26, "AI Project Builder", "Generate Android, web and backend projects with exportable source.", FeatureGroup.PRODUCTIVITY_CREATION, 7),
        feature(27, "AI Code Studio", "Code generation, explanation, review and debugging. No auto-execution.", FeatureGroup.PRODUCTIVITY_CREATION, 7),
        feature(28, "AI Debugger", "Stack trace analysis, suggested fixes and debug reports.", FeatureGroup.PRODUCTIVITY_CREATION, 7),
        feature(29, "Project Workspace", "Project dashboard, files, history, notes and export.", FeatureGroup.PRODUCTIVITY_CREATION, 7),
        feature(30, "Documents and PDF Studio", "Document and PDF creation, import, extraction and summarization.", FeatureGroup.PRODUCTIVITY_CREATION, 8),
        feature(31, "Study and Education Assistant", "Step-by-step learning across science, maths and programming.", FeatureGroup.PRODUCTIVITY_CREATION, 8),
        feature(32, "YouTube Assistant", "Video search, ideas, scripts, titles, descriptions and hashtags.", FeatureGroup.PRODUCTIVITY_CREATION, 8),
        feature(33, "AI Video Creation Studio", "Guided video pipeline with FULL VIDEO BANA DE command.", FeatureGroup.PRODUCTIVITY_CREATION, 8),
        feature(34, "Image and Camera Vision", "Analysis of user-selected images and screenshots. No hidden capture.", FeatureGroup.PRODUCTIVITY_CREATION, 8),
        feature(35, "Web Search and Research", "Source-based answers, research notes and search history.", FeatureGroup.PRODUCTIVITY_CREATION, 2),

        // F. Settings and advanced tools
        feature(36, "Gemini and AI Model Settings", "Provider configuration, model selection and diagnostics.", FeatureGroup.SETTINGS_TOOLS, 2),
        feature(37, "Answer Modes", "Detailed, short, study, technical, creative and mission answer modes.", FeatureGroup.SETTINGS_TOOLS, 4),
        feature(38, "Pro Gamer Mode", "Gaming dashboard, launch shortcuts and preferences.", FeatureGroup.SETTINGS_TOOLS, 9),
        feature(39, "Theme and Edge Glow", "Dark, light and custom themes, accents and glow intensity. Phase 1 has dark theme only.", FeatureGroup.SETTINGS_TOOLS, 1, FeatureStatus.PARTIAL),
        feature(40, "Device Security and API Keys", "Android Keystore, encrypted storage and backend proxy support.", FeatureGroup.SETTINGS_TOOLS, 10),
        feature(41, "Alarms, Reminders and Morning Brief", "Alarms, reminders, notifications and the daily brief.", FeatureGroup.SETTINGS_TOOLS, 5),
        feature(42, "Termux Activity and Developer Tools", "Termux dashboard, command and script preparation.", FeatureGroup.SETTINGS_TOOLS, 9),
        feature(43, "Additional Settings and Update Center", "Language, notification and voice settings, plus update checks.", FeatureGroup.SETTINGS_TOOLS, 10),
        feature(44, "Diagnostics and System Health", "Connectivity, provider, voice, database and integration tests.", FeatureGroup.SETTINGS_TOOLS, 10)
    )

    private val byId: Map<Int, FeatureDefinition> = all.associateBy { it.id }

    /** Returns the feature with the given number, or null if it does not exist. */
    fun find(id: Int): FeatureDefinition? = byId[id]

    /** All features grouped in master-prompt order. */
    fun byGroup(): Map<FeatureGroup, List<FeatureDefinition>> = all.groupBy { it.group }

    private fun feature(
        id: Int,
        title: String,
        summary: String,
        group: FeatureGroup,
        phase: Int,
        status: FeatureStatus = FeatureStatus.PLANNED
    ) = FeatureDefinition(id, title, summary, group, phase, status)
}
