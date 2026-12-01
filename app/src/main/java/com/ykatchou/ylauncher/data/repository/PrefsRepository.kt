package com.ykatchou.ylauncher.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class HomePrefs(
    val hideStatusBar: Boolean = true,
    val hideNavBar: Boolean = true,
    val leftHandMode: Boolean = false,
    val textSizeScale: Float = 1f,
    val showMediaWidget: Boolean = true,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ylauncher_prefs")

@Singleton
class PrefsRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.dataStore)

    companion object Keys {
        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val HIDE_NAV_BAR = booleanPreferencesKey("hide_nav_bar")
        val LEFT_HAND_MODE = booleanPreferencesKey("left_hand_mode")
        val TEXT_SIZE_SCALE = intPreferencesKey("text_size_scale")
        val SHOW_MEDIA_WIDGET = booleanPreferencesKey("show_media_widget")
    }

    val textSizeScale: Flow<Float> = dataStore.data.map { prefs ->
        ((prefs[TEXT_SIZE_SCALE] ?: 100).coerceIn(85, 130)) / 100f
    }.distinctUntilChanged()

    val homePrefs: Flow<HomePrefs> = dataStore.data.map { p ->
        HomePrefs(
            hideStatusBar = p[HIDE_STATUS_BAR] ?: true,
            hideNavBar = p[HIDE_NAV_BAR] ?: true,
            leftHandMode = p[LEFT_HAND_MODE] ?: false,
            textSizeScale = ((p[TEXT_SIZE_SCALE] ?: 100).coerceIn(85, 130)) / 100f,
            showMediaWidget = p[SHOW_MEDIA_WIDGET] ?: true,
        )
    }.distinctUntilChanged()

    suspend fun setHideStatusBar(hide: Boolean) {
        dataStore.edit { it[HIDE_STATUS_BAR] = hide }
    }

    suspend fun setHideNavBar(hide: Boolean) {
        dataStore.edit { it[HIDE_NAV_BAR] = hide }
    }

    suspend fun setLeftHandMode(enabled: Boolean) {
        dataStore.edit { it[LEFT_HAND_MODE] = enabled }
    }

    suspend fun setTextSizeScale(scalePercent: Int) {
        dataStore.edit { it[TEXT_SIZE_SCALE] = scalePercent.coerceIn(85, 130) }
    }

    suspend fun setShowMediaWidget(show: Boolean) {
        dataStore.edit { it[SHOW_MEDIA_WIDGET] = show }
    }
}
