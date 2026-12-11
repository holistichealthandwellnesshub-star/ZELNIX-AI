package com.zelnix.ai.ui.orb

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.voice.VoiceSettings

/** Foreground voice preferences. Only settings currently consumed by the Android TTS adapter are exposed. */
@Composable
fun VoiceSettingsPanel(
    settings: VoiceSettings,
    message: String?,
    onSave: (VoiceSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var language by remember(settings.languageTag) { mutableStateOf(settings.languageTag) }
    var rate by remember(settings.speechRate) { mutableStateOf(settings.speechRate) }

    ZelnixCard(modifier = modifier.fillMaxWidth()) {
        Text("Voice settings", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(ZelnixSpacing.S))
        OutlinedTextField(
            value = language,
            onValueChange = { language = it },
            label = { Text("Speech language (BCP-47)") },
            supportingText = { Text("Examples: en-IN, hi-IN, en-US") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(ZelnixSpacing.S))
        Text("Speech rate: ${"%.1f".format(rate)}×")
        Slider(
            value = rate,
            onValueChange = { rate = it },
            valueRange = VoiceSettings.MIN_SPEECH_RATE..VoiceSettings.MAX_SPEECH_RATE
        )
        Button(
            onClick = { onSave(settings.copy(languageTag = language, speechRate = rate)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = language.isNotBlank()
        ) {
            Text("Save voice settings")
        }
        message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            "The selected language must also be supported by the speech engine installed on your phone.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
