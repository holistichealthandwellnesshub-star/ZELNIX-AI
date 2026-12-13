package com.zelnix.ai.ui.dashboard

/** A dashboard tile. [featureId] points into the 44-feature registry. */
data class DashboardTile(val title: String, val featureId: Int)

data class DashboardSection(val title: String, val tiles: List<DashboardTile>)

/**
 * The five dashboard sections from the master prompt.
 * Tiles that share one feature system use the same featureId.
 */
object DashboardLayout {
    val sections: List<DashboardSection> = listOf(
        DashboardSection(
            "Core tools",
            listOf(
                DashboardTile("AI Model", 36),
                DashboardTile("Voice Engine", 9),
                DashboardTile("Voice Pack", 10),
                DashboardTile("Camera Vision", 34),
                DashboardTile("Chat", 13),
                DashboardTile("Conversation", 12),
                DashboardTile("Documents", 30),
                DashboardTile("AI Mission Mode", 7)
            )
        ),
        DashboardSection(
            "Phone & automation",
            listOf(
                DashboardTile("Automation", 20),
                DashboardTile("Live Screen Share", 22),
                DashboardTile("Phone Control", 18),
                DashboardTile("WhatsApp Assistant", 21),
                DashboardTile("Wake Word", 11),
                DashboardTile("Termux Agent", 23),
                DashboardTile("Phone Unlock Integration", 19),
                DashboardTile("Alarms & Reminders", 41)
            )
        ),
        DashboardSection(
            "Personal",
            listOf(
                DashboardTile("Personalization", 16),
                DashboardTile("Preferences", 16),
                DashboardTile("Personality Mode", 8),
                DashboardTile("Language Lock", 14),
                DashboardTile("Memories", 15),
                DashboardTile("Owner & Guest", 17),
                DashboardTile("Reminders", 41)
            )
        ),
        DashboardSection(
            "Tools & settings",
            listOf(
                DashboardTile("Termux Activity", 42),
                DashboardTile("Pro Gamer Mode", 38),
                DashboardTile("Theme", 39),
                DashboardTile("Edge Glow", 39),
                DashboardTile("Permissions", 24),
                DashboardTile("Device Security", 40),
                DashboardTile("API Key", 40),
                DashboardTile("Additional Settings", 43),
                DashboardTile("Update", 43)
            )
        ),
        DashboardSection(
            "Diagnostics",
            listOf(
                DashboardTile("Web Search Test", 44),
                DashboardTile("AI Provider Test", 44),
                DashboardTile("Voice Test", 44),
                DashboardTile("System Health", 44)
            )
        )
    )
}
