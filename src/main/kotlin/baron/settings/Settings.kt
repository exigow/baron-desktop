package baron.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.invoice.PaymentMethods
import baron.invoice.paste.SmartPaste
import baron.invoice.service.Shops
import baron.language.Language
import baron.themes.ThemeChoice.Companion.currentTheme
import baron.util.JsonFile
import baron.util.PathManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.math.roundToLong

class Settings(
    private val preferencesFile: JsonFile<SettingsState>,
    private val workspaceFile: JsonFile<WorkspaceState>
) {
    var preferences by mutableStateOf(preferencesFile.state)
        private set
    var warningsTab by mutableStateOf(workspaceFile.state.warningsTab)
        private set
    val workspace get() = workspaceFile.state
    val uiScale get() = preferences.uiScale.takeIf { it in UI_SCALES } ?: FULL_SCALE
    val language get() = preferences.language ?: Language.detect()
    val defaultPrice get() = preferences.defaultPrice?.let { (it * GROSZE_PER_ZLOTY).roundToLong() }

    init {
        preferencesFile.update(SettingsState::withNewToolWindows)
        preferences = preferencesFile.state
        currentTheme = preferences.theme
        Shops.enabled = preferences.shops
        PaymentMethods.language = language
        SmartPaste.enabled = preferences.smartPaste
        if (!preferencesFile.path.exists()) preferencesFile.save(force = true)
    }

    fun reload() {
        if (!preferencesFile.reload()) return
        preferencesFile.update(SettingsState::withNewToolWindows)
        applyPreferences()
    }

    fun prefer(change: (SettingsState) -> SettingsState) {
        preferencesFile.update(change)
        preferencesFile.save()
        applyPreferences()
    }

    fun keep(change: (WorkspaceState) -> WorkspaceState) {
        workspaceFile.update(change)
        workspaceFile.save()
        warningsTab = workspace.warningsTab
    }

    suspend fun keepLater(change: (WorkspaceState) -> WorkspaceState) {
        workspaceFile.update(change)
        delay(SAVE_DELAY_MILLIS)
        withContext(Dispatchers.IO) { flush() }
    }

    fun flush() {
        workspaceFile.save()
        preferencesFile.save()
    }

    fun delete() {
        workspaceFile.delete()
        preferencesFile.delete()
    }

    private fun applyPreferences() {
        preferences = preferencesFile.state
        currentTheme = preferences.theme
        Shops.enabled = preferences.shops
        PaymentMethods.language = language
        SmartPaste.enabled = preferences.smartPaste
    }

    companion object {
        const val FULL_SCALE = 100
        const val SAVE_DELAY_MILLIS = 300L
        val UI_SCALES = listOf(100, 125, 150, 175, 200)

        fun load(settingsFile: Path = PathManager.settingsFile, workspaceFile: Path = PathManager.workspaceFile) =
            Settings(
                JsonFile(settingsFile, SettingsState.serializer(), SettingsState()),
                JsonFile(workspaceFile, WorkspaceState.serializer(), WorkspaceState())
            )

        fun <T> Set<T>.toggled(item: T) =
            if (item in this) this - item else this + item
    }
}
