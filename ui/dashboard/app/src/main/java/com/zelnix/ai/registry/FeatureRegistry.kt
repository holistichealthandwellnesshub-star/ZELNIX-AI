package com.zelnix.ai.registry

import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.domain.model.FeatureDefinition
import com.zelnix.ai.domain.model.FeatureGroup

/**
 * Complete registry of the 44 ZELNIX AI feature systems.
 *
 * Statuses reflect the state after Phase 4 and assume the project builds. No feature is
 * IMPLEMENTED until it has been verified on a device. Update a status only when it is true,
 * and keep [FeatureDefinition.note] in step with it.
 */
object FeatureRegistry {

    val all: List<FeatureDefinition> = listOf(
        // A. Core interface and intelligence
        feature(1, "ZELNIX Main Dashboard", "Futuristic dashboard with greeting, status and feature cards.", FeatureGroup.CORE_INTELLIGENCE, 1, FeatureStatus.PARTIAL,
            note = "Built: greeting that uses your name, real AI provider status, a guest-mode banner, feature tiles and a button to the voice assistant. Not built: Morning Brief, and a memory shortcut on the home screen (Memories is under All settings)."),
        feature(2, "Futuristic AI Orb", "Glowing orb with idle, listening, thinking, speaking, interrupted and error states.", FeatureGroup.CORE_INTELLIGENCE, 1, FeatureStatus.PARTIAL,
            note = "Built: all six states, driven by the real voice state on the Voice screen, plus Thinking in chat. Not built: custom glow intensity. The Orb does not yet respect Android's remove-animations setting. Not yet verified on a device."),
        feature(3, "Advanced AI Intelligence", "Context-aware reasoning, intent recognition and task planning.", FeatureGroup.CORE_INTELLIGENCE, 2, FeatureStatus.PARTIAL,
            note = "Built: replies use recent chat history, your saved notes and your preferences. Not built: goal understanding, task planning and result verification. The AI model does all reasoning."),
        feature(4, "NEXORA Intelligence Core", "Intent engine, outcome graph, task routing and workflow planning.", FeatureGroup.CORE_INTELLIGENCE, 2, FeatureStatus.PARTIAL,
            note = "Built: a rule-based intent engine that picks a style hint from keywords. It knows very little Hindi or Hinglish. Not built: outcome graph, task routing, workflow planning and multi-agent coordination."),
        feature(5, "Multi-AI Provider System", "OpenAI and Gemini integration with model selection and fallback.", FeatureGroup.CORE_INTELLIGENCE, 2, FeatureStatus.PARTIAL,
            note = "Built: OpenAI and Gemini clients, key setup, model choice, connection tests and opt-in fallback. Not yet verified against the live APIs. Context trimming uses an estimate, and replies are not streamed."),
        feature(6, "AI Agent System", "Specialized agents, delegation, coordination and result consolidation.", FeatureGroup.CORE_INTELLIGENCE, 6),
        feature(7, "AI Mission Mode", "Missions with task breakdown, approval checkpoints and history.", FeatureGroup.CORE_INTELLIGENCE, 6),
        feature(8, "AI Personality and Character", "Friendly, professional, funny, serious, motivational, Jarvis-style and casual modes.", FeatureGroup.CORE_INTELLIGENCE, 4, FeatureStatus.PARTIAL,
            note = "Built: seven personalities (Friendly, Professional, Funny, Serious, Motivational, Jarvis-style, Casual) plus a custom character description, saved separately for Owner and Guest. These are written instructions added to every request, so a model follows them well but not perfectly, and Jarvis-style is only a tone. Not built: custom response behavior beyond your standing instructions (see feature 16). Not yet verified on a device."),
        // B. Voice and communication
        feature(9, "Advanced Voice Engine", "Speech-to-text, text-to-speech, interruption and voice state management.", FeatureGroup.VOICE_COMMUNICATION, 3, FeatureStatus.PARTIAL,
            note = "Built: speech-to-text with the phone's recognizer (language choice, partial results), text-to-speech, provider choice, phone-voice speed, audio focus while speaking, tap-to-interrupt and a voice state machine. Not built: echo prevention and voice activity detection. The app avoids echo by never listening while it speaks, and relies on the recognizer to find the end of speech. Recognition may need internet and may send audio to Google. Not yet verified on a device."),
        feature(10, "Voice Pack and Voice Identity", "ElevenLabs voices with Android TTS fallback.", FeatureGroup.VOICE_COMMUNICATION, 3, FeatureStatus.PARTIAL,
            note = "Built: ElevenLabs with your own key, voice ID and model, an always-reported fallback to the phone voice, and a real preview. Not built: a catalogue of voice packs to choose from; you enter a voice ID yourself. ElevenLabs receives the spoken text. Not yet verified on a device."),
        feature(11, "Wake Word System", "Hey ZELNIX and custom wake phrases with visible microphone status.", FeatureGroup.VOICE_COMMUNICATION, 3, FeatureStatus.PARTIAL,
            note = "Built: built-in and custom phrases with fuzzy matching, a visible notification while listening, permission checks, an automatic stop after 2 hours, and a stop on every profile switch. This is not a dedicated wake-word engine. It repeatedly runs the speech recognizer, so it can miss phrases, uses more battery, and the recognizer may send audio to Google. \"ZELNIX\" is an invented word that is often misheard. Not yet verified on a device."),
        feature(12, "Continuous Conversation", "Continuous voice sessions, barge-in and session recovery.", FeatureGroup.VOICE_COMMUNICATION, 3, FeatureStatus.PARTIAL,
            note = "Built: voice and text in the same chat, a keep-talking mode, conversation context and history, stop and tap-to-interrupt. Not built: interrupting by speaking over the assistant, and session recovery after the app is closed. Not yet verified on a device."),
        feature(13, "AI Chat System", "Chat history, search, rename, delete, copy and regenerate.", FeatureGroup.VOICE_COMMUNICATION, 2, FeatureStatus.REQUIRES_CONFIGURATION,
            note = "Every listed subfeature is built, plus a Remember button on each message. Chats are separate for Owner and Guest. Replies need your own API key (AI Model screen). Chats are stored unencrypted on this device. Not yet verified on a real device."),
        feature(14, "Language Intelligence", "Hindi, English and Hinglish with language detection and Language Lock.", FeatureGroup.VOICE_COMMUNICATION, 4, FeatureStatus.PARTIAL,
            note = "Built: a reply language choice (English, Hindi in Devanagari, Hinglish in Roman letters), Language Lock, and a rough automatic detection of Hindi, Hinglish and English from script and common words. The detection is a heuristic, not AI, and says nothing when it is unsure. The spoken language is a separate setting in Voice settings. Not built: other languages, detection beyond those three, and a single combined spoken-and-written setting. Not yet verified on a device."),

        // C. Memory and personalization
        feature(15, "Advanced Memory System", "Conversation, personal, task, session, preference and project memory.", FeatureGroup.MEMORY_PERSONALIZATION, 4, FeatureStatus.PARTIAL,
            note = "Built: notes you save yourself (personal, preference, task and project categories; the assistant never saves on its own), session notes tied to one chat, search, edit, delete, clear all, an on/off switch per profile, and a prompt block that presents notes as facts, not instructions. Conversation memory is the saved chat history. Saved notes are sent to your AI provider with every message while memory is on. Not built: automatic memory, encryption of notes, and project memory linked to a project workspace, which arrives in Phase 7. Not yet verified on a device."),
        feature(16, "Personalization and Preferences", "Custom instructions, response style and preferred language.", FeatureGroup.MEMORY_PERSONALIZATION, 4, FeatureStatus.PARTIAL,
            note = "Built: your name, custom character, standing instructions, answer style, format style, reply language and a reset, separate for Owner and Guest, with a check that refuses passwords and keys. Voice preferences live in Voice settings. Not built: other preference types such as notification or theme preferences, which arrive with their features. Not yet verified on a device."),
        feature(17, "Owner and Guest System", "Owner and guest modes with isolated sessions and data.", FeatureGroup.MEMORY_PERSONALIZATION, 4, FeatureStatus.PARTIAL,
            note = "Built: Owner and Guest profiles with separate chats, notes and preferences, a clean guest session that is deleted when it ends and at the next owner start, an allow-list that keeps guests out of AI Model, Voice and Wake word settings, wake listening stopped on every switch, and Android's screen-lock check to return to Owner. Not built: a real security boundary. Guest mode hides data inside the app but does not protect against someone using your unlocked phone, chats are not encrypted, and guests use your AI account. Not yet verified on a device."),

        // D. Android phone and automation
        feature(18, "Phone Control", "Open apps and system screens, contact lookup and call assistance.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(19, "Phone Unlock Integration", "Android authentication and biometric support. Never bypasses device security.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(20, "Automation Engine", "Command recognition, action registry, confirmations and history.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(21, "WhatsApp and Telegram Assistant", "Drafting, rewriting and translation. The user approves every send.", FeatureGroup.PHONE_AUTOMATION, 5),
        feature(22, "Live Screen Share", "MediaProjection with user consent and a visible notification.", FeatureGroup.PHONE_AUTOMATION, 9),
        feature(23, "Termux Agent", "Generate commands and scripts. Execution only with user approval.", FeatureGroup.PHONE_AUTOMATION, 9),
        feature(24, "App Permission Manager", "Permission status, explanations and troubleshooting.", FeatureGroup.PHONE_AUTOMATION, 3, FeatureStatus.PARTIAL,
            note = "Built: microphone and notification status, plain-language reasons, request and open-settings actions, and troubleshooting tips. Contacts, camera, storage and screen-sharing permissions are not listed because the features that need them do not exist yet. Not yet verified on a device."),
        feature(25, "Wake and Background Service Manager", "Foreground service, visible notification and recovery.", FeatureGroup.PHONE_AUTOMATION, 3, FeatureStatus.PARTIAL,
            note = "Built: a foreground service with a visible notification and a Stop button, status, user-controlled start, and battery-settings guidance. Not built: automatic recovery. By design the service is never restarted without you. Not yet verified on a device."),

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
        feature(35, "Web Search and Research", "Source-based answers, research notes and search history.", FeatureGroup.PRODUCTIVITY_CREATION, 2,
            note = "Not built. A search provider has not been chosen yet, so the assistant cannot browse the web."),

        // F. Settings and advanced tools
        feature(36, "Gemini and AI Model Settings", "Provider configuration, model selection and diagnostics.", FeatureGroup.SETTINGS_TOOLS, 2, FeatureStatus.REQUIRES_CONFIGURATION,
            note = "Built: provider choice, key save, replace and delete, model name, key check, model test and fallback switch. Needs your own API key. Owner only: guests cannot open it. Not yet verified against the live APIs."),
        feature(37, "Answer Modes", "Detailed, short, study, technical, creative and mission answer modes.", FeatureGroup.SETTINGS_TOOLS, 4, FeatureStatus.PARTIAL,
            note = "Built: Balanced, Detailed, Short, Study, Technical and Creative answer styles, a plan-only Mission style, and standing instructions as custom answer behavior. Each is written guidance added to the request, so results depend on the model. Not built: real mission planning with tracking and approval steps, which is feature 7 in Phase 6. Not yet verified on a device."),
        feature(38, "Pro Gamer Mode", "Gaming dashboard, launch shortcuts and preferences.", FeatureGroup.SETTINGS_TOOLS, 9),
        feature(39, "Theme and Edge Glow", "Dark, light and custom themes, accents and glow intensity. Phase 1 has dark theme only.", FeatureGroup.SETTINGS_TOOLS, 1, FeatureStatus.PARTIAL,
            note = "Only the dark theme with cyan and mint accents exists. Light and custom themes, Edge Glow and glow intensity are not built."),
        feature(40, "Device Security and API Key Management", "Android Keystore, encrypted storage and backend proxy support.", FeatureGroup.SETTINGS_TOOLS, 10, FeatureStatus.PARTIAL,
            note = "Built early for Phase 2 and used by Phase 3: Keystore-encrypted storage of AI and ElevenLabs keys, key replacement and deletion, and HTTPS-only networking. Not built: backend proxy, session security and security diagnostics. The Keystore path has only been unit-tested with a software key."),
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
        status: FeatureStatus = FeatureStatus.PLANNED,
        note: String? = null
    ) = FeatureDefinition(id, title, summary, group, phase, status, note)
}
