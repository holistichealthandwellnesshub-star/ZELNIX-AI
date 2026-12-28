package com.zelnix.ai.ui.integration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zelnix.ai.integration.IntegrationCatalog
import com.zelnix.ai.integration.IntegrationProvider
import com.zelnix.ai.integration.IntegrationStatus

@Composable
fun IntegrationStatusScreen(
    modifier: Modifier = Modifier,
    onConfigure: (IntegrationProvider) -> Unit = {}
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 8.dp)) {
                Text("Integrations", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Connect providers only after reviewing their permissions and privacy settings.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        items(IntegrationCatalog.providers, key = { it.id }) { provider ->
            Card(onClick = { onConfigure(provider) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(provider.name, style = MaterialTheme.typography.titleMedium)
                    Text(provider.purpose, style = MaterialTheme.typography.bodyMedium)
                    val label = when (provider.status) {
                        IntegrationStatus.NOT_CONFIGURED -> "Not connected"
                        IntegrationStatus.CONNECTED -> "Connected"
                        IntegrationStatus.NEEDS_ATTENTION -> "Needs attention"
                        IntegrationStatus.DISABLED -> "Disabled"
                    }
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}