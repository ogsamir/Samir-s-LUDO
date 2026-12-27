package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GameMode
import com.example.game.PlayerColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ludoDataStore by preferencesDataStore(name = "samir_ludo_prefs")

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val tripleSixForfeits: Boolean = true,
    val autoMoveSingle: Boolean = true,
    val lastMode: GameMode = GameMode.PASS_AND_PLAY,
    val lastPlayerCount: Int = 4,
    val lastHumanColor: PlayerColor = PlayerColor.RED,
)

class LudoPreferences(private val context: Context) {
    private object Keys {
        val SOUND = booleanPreferencesKey("sound_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val TRIPLE_SIX = booleanPreferencesKey("triple_six_forfeits")
        val AUTO_MOVE = booleanPreferencesKey("auto_move_single")
        val LAST_MODE = stringPreferencesKey("last_mode")
        val LAST_PLAYER_COUNT = intPreferencesKey("last_player_count")
        val LAST_HUMAN_COLOR = stringPreferencesKey("last_human_color")
    }

    val preferencesFlow: Flow<UserPreferences> = context.ludoDataStore.data.map { prefs ->
        UserPreferences(
            soundEnabled = prefs[Keys.SOUND] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            tripleSixForfeits = prefs[Keys.TRIPLE_SIX] ?: true,
            autoMoveSingle = prefs[Keys.AUTO_MOVE] ?: true,
            lastMode = prefs[Keys.LAST_MODE]
                ?.let { runCatching { GameMode.valueOf(it) }.getOrNull() }
                ?: GameMode.PASS_AND_PLAY,
            lastPlayerCount = (prefs[Keys.LAST_PLAYER_COUNT] ?: 4).coerceIn(2, 4),
            lastHumanColor = prefs[Keys.LAST_HUMAN_COLOR]
                ?.let { runCatching { PlayerColor.valueOf(it) }.getOrNull() }
                ?: PlayerColor.RED,
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setTripleSixForfeits(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.TRIPLE_SIX] = enabled }
    }

    suspend fun setAutoMoveSingle(enabled: Boolean) {
        context.ludoDataStore.edit { it[Keys.AUTO_MOVE] = enabled }
    }

    suspend fun saveSetup(mode: GameMode, playerCount: Int, humanColor: PlayerColor) {
        context.ludoDataStore.edit {
            it[Keys.LAST_MODE] = mode.name
            it[Keys.LAST_PLAYER_COUNT] = playerCount.coerceIn(2, 4)
            it[Keys.LAST_HUMAN_COLOR] = humanColor.name
        }
    }
}
