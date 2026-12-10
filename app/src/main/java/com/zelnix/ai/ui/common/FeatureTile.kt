package com.zelnix.ai.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelnix.ai.designsystem.components.ZelnixCard
import com.zelnix.ai.designsystem.components.ZelnixIconBadge
import com.zelnix.ai.designsystem.theme.ZelnixColors
import com.zelnix.ai.designsystem.theme.ZelnixSpacing
import com.zelnix.ai.domain.model.FeatureDefinition
import com.zelnix.ai.registry.featureIcon

/** One tappable dashboard tile: icon badge, title and the real feature status. */
@Composable
fun FeatureTile(
    title: String,
    feature: FeatureDefinition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ZelnixCard(
        modifier = modifier.heightIn(min = 116.dp),
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(ZelnixSpacing.M)
    ) {
        ZelnixIconBadge(icon = featureIcon(feature.id))
        Spacer(modifier = Modifier.height(ZelnixSpacing.M))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ZelnixColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(ZelnixSpacing.XS))
        Text(
            text = feature.status.label,
            style = MaterialTheme.typography.labelMedium,
            color = ZelnixColors.TextSecondary,
            maxLines = 1
        )
    }
}

/** Two-column grid of tiles. Built from Rows so it can sit inside a scrolling Column. */
@Composable
fun FeatureTileGrid(
    tiles: List<Pair<String, FeatureDefinition>>,
    onTileClick: (FeatureDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZelnixSpacing.M)
    ) {
        tiles.chunked(2).forEach { rowTiles ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(ZelnixSpacing.M)
            ) {
                rowTiles.forEach { (title, feature) ->
                    FeatureTile(
                        title = title,
                        feature = feature,
                        onClick = { onTileClick(feature) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                if (rowTiles.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
