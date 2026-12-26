package app.novafiles.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.novafiles.core.model.SortOption
import app.novafiles.core.model.SortOrder
import app.novafiles.core.model.ThemeMode
import app.novafiles.core.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "novafiles_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val useDynamicColor: Boolean = true,
    val floatingNavBar: Boolean = true,
    val viewMode: ViewMode = ViewMode.LIST,
    val sortOption: SortOption = SortOption.DATE,
    val sortOrder: SortOrder = SortOrder.DESC,
    val foldersFirst: Boolean = true,
    val showHiddenFiles: Boolean = false,
    val confirmBeforeDelete: Boolean = true,
    val largeFileThresholdMb: Int = 50,
    val favoritePaths: Set<String> = emptySet(),
    val recentOpenedPaths: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val hapticsEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FLOATING_NAV_BAR = booleanPreferencesKey("floating_nav_bar")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val FOLDERS_FIRST = booleanPreferencesKey("folders_first")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
        val CONFIRM_DELETE = booleanPreferencesKey("confirm_before_delete")
        val LARGE_THRESHOLD_MB = intPreferencesKey("large_threshold_mb")
        val FAVORITES = stringSetPreferencesKey("favorite_paths")
        val RECENT_OPENED = stringPreferencesKey("recent_opened_paths")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
    }

    val preferences: Flow<UserPreferences> = context.novaDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.AMOLED
        val view = prefs[Keys.VIEW_MODE]?.let { runCatching { ViewMode.valueOf(it) }.getOrNull() }
            ?: ViewMode.LIST
        val sortOpt = prefs[Keys.SORT_OPTION]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() }
            ?: SortOption.DATE
        val sortOrd = prefs[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
            ?: SortOrder.DESC
        val recentRaw = prefs[Keys.RECENT_OPENED].orEmpty()
        val recentList = if (recentRaw.isBlank()) emptyList() else recentRaw.split('\n').filter { it.isNotBlank() }
        val searchesRaw = prefs[Keys.RECENT_SEARCHES].orEmpty()
        val searchesList = if (searchesRaw.isBlank()) emptyList() else searchesRaw.split('\n').filter { it.isNotBlank() }

        UserPreferences(
            themeMode = theme,
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            floatingNavBar = prefs[Keys.FLOATING_NAV_BAR] ?: true,
            viewMode = view,
            sortOption = sortOpt,
            sortOrder = sortOrd,
            foldersFirst = prefs[Keys.FOLDERS_FIRST] ?: true,
            showHiddenFiles = prefs[Keys.SHOW_HIDDEN] ?: false,
            confirmBeforeDelete = prefs[Keys.CONFIRM_DELETE] ?: true,
            largeFileThresholdMb = prefs[Keys.LARGE_THRESHOLD_MB] ?: 50,
            favoritePaths = prefs[Keys.FAVORITES] ?: emptySet(),
            recentOpenedPaths = recentList,
            recentSearches = searchesList,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.novaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setFloatingNavBar(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.FLOATING_NAV_BAR] = enabled }
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.novaDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setSort(option: SortOption, order: SortOrder) {
        context.novaDataStore.edit {
            it[Keys.SORT_OPTION] = option.name
            it[Keys.SORT_ORDER] = order.name
        }
    }

    suspend fun setFoldersFirst(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.FOLDERS_FIRST] = enabled }
    }

    suspend fun setShowHidden(show: Boolean) {
        context.novaDataStore.edit { it[Keys.SHOW_HIDDEN] = show }
    }

    suspend fun setConfirmBeforeDelete(confirm: Boolean) {
        context.novaDataStore.edit { it[Keys.CONFIRM_DELETE] = confirm }
    }

    suspend fun setLargeFileThresholdMb(mb: Int) {
        context.novaDataStore.edit { it[Keys.LARGE_THRESHOLD_MB] = mb.coerceIn(1, 5000) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun toggleFavorite(path: String) {
        context.novaDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(path)) {
                current.remove(path)
            }
            prefs[Keys.FAVORITES] = current
        }
    }

    suspend fun recordRecentOpened(path: String) {
        context.novaDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_OPENED]
                ?.split('\n')
                ?.filter { it.isNotBlank() && it != path }
                ?.toMutableList()
                ?: mutableListOf()
            current.add(0, path)
            prefs[Keys.RECENT_OPENED] = current.take(25).joinToString("\n")
        }
    }

    suspend fun recordRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        context.novaDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                ?.split('\n')
                ?.filter { it.isNotBlank() && !it.equals(trimmed, ignoreCase = true) }
                ?.toMutableList()
                ?: mutableListOf()
            current.add(0, trimmed)
            prefs[Keys.RECENT_SEARCHES] = current.take(10).joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        context.novaDataStore.edit { it[Keys.RECENT_SEARCHES] = "" }
    }
}
