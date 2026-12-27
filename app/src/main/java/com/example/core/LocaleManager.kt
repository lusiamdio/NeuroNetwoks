package com.example.core

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.localeDataStore by preferencesDataStore(name = "neuro_prefs")

enum class AppLanguage(val tag: String, val nativeName: String, val shortCode: String) {
    ENGLISH("en", "English", "EN"),
    PORTUGUESE("pt", "Português", "PT"),
    FRENCH("fr", "Français", "FR");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val clean = tag?.trim()?.lowercase()?.take(2)
            return entries.firstOrNull { it.tag == clean } ?: ENGLISH
        }

        fun systemDefault(): AppLanguage {
            val sysLang = Locale.getDefault().language.lowercase().take(2)
            return fromTag(sysLang)
        }
    }
}

/**
 * Wraps the Activity context while overriding only [getResources] with a localized configuration
 * context. This enables instant live language switching in Compose without breaking
 * `context.findActivity()` / `FragmentActivity` lookups used by Credential Manager & BiometricPrompt.
 */
class ActivityPreservingLocaleWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

object LocaleManager {
    private val KEY_LANGUAGE = stringPreferencesKey("app_language_tag")

    fun observeLanguage(context: Context): Flow<AppLanguage> {
        return context.localeDataStore.data.map { prefs ->
            val saved = prefs[KEY_LANGUAGE]
            if (saved.isNullOrBlank()) AppLanguage.systemDefault() else AppLanguage.fromTag(saved)
        }
    }

    suspend fun setLanguage(context: Context, language: AppLanguage) {
        context.localeDataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.tag
        }
    }

    fun localizedConfig(base: Configuration, language: AppLanguage): Configuration {
        val locale = Locale.forLanguageTag(language.tag)
        return Configuration(base).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }

    fun wrapContextPreservingActivity(base: Context, language: AppLanguage): Context {
        val config = localizedConfig(base.resources.configuration, language)
        val resContext = base.createConfigurationContext(config)
        return ActivityPreservingLocaleWrapper(base, resContext.resources)
    }

    fun wrapContext(base: Context, language: AppLanguage): Context {
        val config = localizedConfig(base.resources.configuration, language)
        return base.createConfigurationContext(config)
    }
}
