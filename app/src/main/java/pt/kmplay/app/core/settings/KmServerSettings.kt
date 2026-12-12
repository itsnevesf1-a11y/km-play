package pt.kmplay.app.core.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kmSettings by preferencesDataStore(name = "km_play_settings")

class KmServerSettings(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("server_base_url")

    val serverBaseUrl: Flow<String> = context.kmSettings.data.map { preferences ->
        preferences[baseUrlKey].orEmpty()
    }

    suspend fun saveServerBaseUrl(value: String) {
        val normalized = value.trim().trimEnd('/')
        require(normalized.isEmpty() || normalized.startsWith("https://") || normalized.startsWith("http://")) {
            "O endereço do servidor deve começar por http:// ou https://."
        }
        context.kmSettings.edit { preferences ->
            if (normalized.isEmpty()) preferences.remove(baseUrlKey)
            else preferences[baseUrlKey] = "$normalized/"
        }
    }
}
