package com.zelnix.ai.registry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Maps feature numbers to icons. Kept in the UI layer (not the domain model)
 * so the domain package stays free of Compose dependencies.
 */
fun featureIcon(featureId: Int): ImageVector = when (featureId) {
    1 -> Icons.Filled.Dashboard
    2 -> Icons.Filled.AutoAwesome
    3 -> Icons.Filled.Psychology
    4 -> Icons.Filled.Hub
    5 -> Icons.Filled.Cloud
    6 -> Icons.Filled.Groups
    7 -> Icons.Filled.Flag
    8 -> Icons.Filled.Mood
    9 -> Icons.Filled.GraphicEq
    10 -> Icons.Filled.RecordVoiceOver
    11 -> Icons.Filled.Hearing
    12 -> Icons.Filled.Forum
    13 -> Icons.AutoMirrored.Filled.Chat
    14 -> Icons.Filled.Translate
    15 -> Icons.Filled.Memory
    16 -> Icons.Filled.Tune
    17 -> Icons.Filled.Person
    18 -> Icons.Filled.PhoneAndroid
    19 -> Icons.Filled.Fingerprint
    20 -> Icons.Filled.Bolt
    21 -> Icons.AutoMirrored.Filled.Send
    22 -> Icons.AutoMirrored.Filled.ScreenShare
    23 -> Icons.Filled.Terminal
    24 -> Icons.Filled.Lock
    25 -> Icons.Filled.Notifications
    26 -> Icons.Filled.Build
    27 -> Icons.Filled.Code
    28 -> Icons.Filled.BugReport
    29 -> Icons.Filled.Folder
    30 -> Icons.Filled.Description
    31 -> Icons.Filled.School
    32 -> Icons.Filled.PlayCircle
    33 -> Icons.Filled.Movie
    34 -> Icons.Filled.Image
    35 -> Icons.Filled.Search
    36 -> Icons.Filled.Settings
    37 -> Icons.Filled.Apps
    38 -> Icons.Filled.SportsEsports
    39 -> Icons.Filled.Palette
    40 -> Icons.Filled.Security
    41 -> Icons.Filled.Alarm
    42 -> Icons.Filled.DeveloperMode
    43 -> Icons.Filled.SystemUpdate
    44 -> Icons.Filled.HealthAndSafety
    else -> Icons.Filled.Apps
}
