package com.zelnix.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Single-activity host.
 *
 * TEMPORARY CONTENT: this placeholder only proves the project launches.
 * It is replaced with the real ZelnixTheme + NavHost in Batch 5.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF05080C)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "ZELNIX AI", color = Color(0xFF22D3EE))
            }
        }
    }
}
