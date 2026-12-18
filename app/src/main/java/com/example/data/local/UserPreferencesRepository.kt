package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.data.model.ThemeModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "menim_mehellem_prefs")

enum class MapProviderType(val label: String) {
  OPEN_STREET_MAP("OpenStreetMap Vector"),
  GOOGLE_MAPS("Google Maps Hybrid"),
  MAPBOX("Mapbox Smart Grid");

  companion object {
    fun safe(raw: String?): MapProviderType =
      entries.firstOrNull { it.name == raw } ?: OPEN_STREET_MAP
  }
}

data class UserSettingsSnapshot(
  val language: AppLanguage = AppLanguage.AZ,
  val themeMode: ThemeModePreference = ThemeModePreference.SYSTEM,
  val onboardingDone: Boolean = false,
  val mapProvider: MapProviderType = MapProviderType.OPEN_STREET_MAP,
  val selectedCity: String = "Bakı",
  val selectedDistrict: String = "Yasamal",
  val selectedNeighborhood: String = "Yeni Yasamal",
)

class UserPreferencesRepository(context: Context) {
  private val store = context.applicationContext.dataStore

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language_code")
    val THEME = stringPreferencesKey("theme_mode")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val MAP_PROVIDER = stringPreferencesKey("map_provider")
    val CITY = stringPreferencesKey("selected_city")
    val DISTRICT = stringPreferencesKey("selected_district")
    val NEIGHBORHOOD = stringPreferencesKey("selected_neighborhood")
  }

  val settingsFlow: Flow<UserSettingsSnapshot> =
    store.data.map { prefs ->
      UserSettingsSnapshot(
        language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
        themeMode = ThemeModePreference.safe(prefs[Keys.THEME]),
        onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
        mapProvider = MapProviderType.safe(prefs[Keys.MAP_PROVIDER]),
        selectedCity = prefs[Keys.CITY] ?: "Bakı",
        selectedDistrict = prefs[Keys.DISTRICT] ?: "Yasamal",
        selectedNeighborhood = prefs[Keys.NEIGHBORHOOD] ?: "Yeni Yasamal",
      )
    }

  suspend fun setLanguage(language: AppLanguage) {
    store.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setThemeMode(themeMode: ThemeModePreference) {
    store.edit { it[Keys.THEME] = themeMode.name }
  }

  suspend fun setOnboardingDone(done: Boolean) {
    store.edit { it[Keys.ONBOARDING_DONE] = done }
  }

  suspend fun setMapProvider(provider: MapProviderType) {
    store.edit { it[Keys.MAP_PROVIDER] = provider.name }
  }

  suspend fun setTerritory(city: String, district: String, neighborhood: String) {
    store.edit {
      it[Keys.CITY] = city
      it[Keys.DISTRICT] = district
      it[Keys.NEIGHBORHOOD] = neighborhood
    }
  }
}
