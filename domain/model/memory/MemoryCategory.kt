package com.zelnix.ai.domain.model.memory

/** What a note is about. Session memory is not a category: it is any note tied to one chat. */
enum class MemoryCategory(val label: String, val description: String) {
    PERSONAL("Personal", "Facts about you, such as your name or family."),
    PREFERENCE("Preference", "How you like things done."),
    TASK("Task", "Things you are working on or need to do."),
    PROJECT("Project", "Notes about a project.");

    companion object {
        fun fromName(name: String?): MemoryCategory? = entries.firstOrNull { it.name == name }
    }
}
