package com.zelnix.ai.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zelnix.ai.designsystem.components.ZelnixButton
import com.zelnix.ai.designsystem.components.ZelnixButtonStyle
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.registry.FeatureRegistry

/** One "Status" button per feature, linking to its status and scope page. */
@Composable
fun FeatureInfoLinks(
    featureIds: List<Int>,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.S)) {
        featureIds.forEach { id ->
            val title = FeatureRegistry.find(id)?.title ?: return@forEach
            ZelnixButton(
                text = "Status: $title",
                onClick = { onOpen(id) },
                style = ZelnixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
