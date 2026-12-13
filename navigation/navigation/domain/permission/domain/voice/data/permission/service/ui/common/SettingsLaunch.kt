package com.zelnix.ai.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

/** Opens a system settings page. Tries [fallback] if the phone has no page for [intent]. Returns false if neither opens. */
fun openSettings(context: Context, intent: Intent, fallback: Intent? = null): Boolean =
    try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        if (fallback == null) {
            false
        } else {
            try {
                context.startActivity(fallback)
                true
            } catch (e2: ActivityNotFoundException) {
                false
            }
        }
    }
