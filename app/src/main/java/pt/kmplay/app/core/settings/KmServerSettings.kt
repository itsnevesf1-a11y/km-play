package pt.kmplay.app.core.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.google.gson.Gson
import pt.kmplay.app.core.model.AddonConfig

private val Context.kmSettings by preferencesDataStore(name = "km_play_settings")

class KmServerSettings(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("server_base_url")
    private val addonsKey = stringPreferencesKey("custom_stremio_addons")
    private val gson = Gson()

    val serverBaseUrl: Flow<String> = context.kmSettings.data.map { preferences ->
        preferences[baseUrlKey].orEmpty()
    }

    val customAddons: Flow<List<AddonConfig>> = context.kmSettings.data.map { preferences ->
        runCatching { gson.fromJson(preferences[addonsKey].orEmpty(), Array<AddonConfig>::class.java)?.toList().orEmpty() }.getOrDefault(emptyList())
    }

    suspend fun saveCustomAddons(addons: List<AddonConfig>) {
        context.kmSettings.edit { preferences -> preferences[addonsKey] = gson.toJson(addons.distinctBy { it.id }) }
    }

    suspend fun saveServerBaseUrl(value: String) {
        val normalized = value.trim().trimEnd('/')
        require(normalized.isEmpty() || normalized.startsWith("https://", ignoreCase = true)) {
            "Por segurança, o servidor tem de usar HTTPS."
        }
        context.kmSettings.edit { preferences ->
            if (normalized.isEmpty()) preferences.remove(baseUrlKey)
            else preferences[baseUrlKey] = "$normalized/"
        }
    }
}
