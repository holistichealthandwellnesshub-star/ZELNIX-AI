package com.zelnix.ai.data.local

/** Escapes text for use in a SQL LIKE pattern with ESCAPE '\'. */
object LikeEscape {
    fun escape(text: String): String = buildString(text.length) {
        for (c in text) {
            if (c == '\\' || c == '%' || c == '_') append('\\')
            append(c)
        }
    }
}
