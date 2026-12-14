package com.zelnix.ai.domain.model.profile

/** Who is using the app. Each profile has its own chats and memories. */
enum class ProfileId(val displayName: String) {
    OWNER("Owner"),
    GUEST("Guest");

    companion object {
        fun fromName(name: String?): ProfileId? = entries.firstOrNull { it.name == name }
    }
}
