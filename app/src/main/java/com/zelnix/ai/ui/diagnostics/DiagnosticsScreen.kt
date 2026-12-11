package com.zelnix.ai.ui.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zelnix.ai.diagnostics.DiagnosticReportFactory

@Composable
fun DiagnosticsScreen(modifier: Modifier = Modifier) {
    val report = DiagnosticReportFactory.create()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 8.dp)) {
                Text("Diagnostics", style = MaterialTheme.typography.headlineMedium)
                Text("${report.passedCount} / ${report.totalCount} local checks passed",
                    style = MaterialTheme.typography.bodyMedium)
                Text("These checks do not replace a real Android build or provider test.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        items(report.items, key = { it.name }) { item ->
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (item.passed) "PASS · ${item.name}" else "CHECK · ${item.name}",
                        style = MaterialTheme.typography.titleSmall)
                    Text(item.detail, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}