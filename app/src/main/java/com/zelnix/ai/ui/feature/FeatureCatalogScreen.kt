package com.zelnix.ai.ui.feature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zelnix.ai.feature.FeatureAvailability
import com.zelnix.ai.feature.FeatureCapability
import com.zelnix.ai.feature.FeatureCatalog

@Composable
fun FeatureCatalogScreen(
    onFeatureSelected: (FeatureCapability) -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 8.dp)) {
                Text("ZELNIX AI", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Your assistant features",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(FeatureCatalog.all, key = { it.id }) { feature ->
            Card(
                onClick = { onFeatureSelected(feature) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(feature.title, style = MaterialTheme.typography.titleMedium)
                    Text(feature.description, style = MaterialTheme.typography.bodyMedium)
                    val status = when (feature.availability) {
                        FeatureAvailability.READY -> "Ready"
                        FeatureAvailability.REQUIRES_SETUP -> "Setup required"
                        FeatureAvailability.PLANNED -> "Coming in a later build"
                    }
                    Text(status, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}