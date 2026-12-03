package baron.warnings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.language.Strings.Companion.LocalStrings
import baron.ui.ScreenBar

@Composable
fun WarningsScreen(model: AppModel, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val settings = model.settings
    val preferences = settings.preferences

    fun severityOf(warning: WarningContributor<*>): Severity? =
        (preferences.warningSeverities[warning.name] ?: warning.severity)
            .takeIf { warning.name !in preferences.disabledWarnings }

    fun setSeverity(warning: WarningContributor<*>, severity: Severity?) =
        settings.prefer {
            val off = severity == null
            val disabled = if (off) it.disabledWarnings + warning.name else it.disabledWarnings - warning.name
            val severities = when (severity) {
                null -> it.warningSeverities
                warning.severity -> it.warningSeverities - warning.name
                else -> it.warningSeverities + (warning.name to severity)
            }
            it.copy(disabledWarnings = disabled, warningSeverities = severities)
        }

    fun label(severity: Severity?): String =
        strings.message(
            when (severity) {
                null -> "warnings.severity.disabled"
                Severity.Warning -> "warnings.severity.warning"
                Severity.Error -> "warnings.severity.error"
            }
        )
    Scaffold(
        modifier,
        topBar = { ScreenBar(strings.message("settings.warnings"), onBack = { model.navigation.back() }) }
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding)
                .fillMaxSize()
                .testTag("warnings.settings")
        ) {
            items(WarningContributor.ALL, key = { it.name }) { warning ->
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(warning.label(strings), style = MaterialTheme.typography.titleMedium)
                    Text(
                        warning.description(strings),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (severity in listOf(null, Severity.Warning, Severity.Error)) {
                            FilterChip(
                                severityOf(warning) == severity,
                                { setSeverity(warning, severity) },
                                { Text(label(severity)) },
                                Modifier.testTag("warning.${warning.name}.${severity?.name ?: "Disabled"}")
                            )
                        }
                    }
                }
            }
        }
    }
}
