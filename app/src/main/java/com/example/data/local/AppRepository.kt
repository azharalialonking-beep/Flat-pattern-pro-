package com.example.data.local

import android.content.Context
import com.example.i18n.AppLanguage
import com.example.model.LengthUnit
import com.example.model.MaterialPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppRepository(private val dao: FlatPatternDao) {
    val favorites: Flow<List<FavoriteCalculatorEntity>> = dao.observeFavorites()
    val recents: Flow<List<RecentCalculatorEntity>> = dao.observeRecents()
    val history: Flow<List<CalculationHistoryEntity>> = dao.observeHistory()
    val measurements: Flow<List<MeasurementEntryEntity>> = dao.observeMeasurements()

    suspend fun toggleFavorite(calculatorId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavorite(calculatorId)
        else dao.addFavorite(FavoriteCalculatorEntity(calculatorId))
    }

    suspend fun recordRecent(calculatorId: String) {
        dao.upsertRecent(RecentCalculatorEntity(calculatorId))
    }

    suspend fun saveHistory(entry: CalculationHistoryEntity) = dao.insertHistory(entry)
    suspend fun deleteHistory(id: Long) = dao.deleteHistory(id)
    suspend fun clearHistory() = dao.clearHistory()

    suspend fun addMeasurement(entry: MeasurementEntryEntity) = dao.insertMeasurement(entry)
    suspend fun updateMeasurement(entry: MeasurementEntryEntity) = dao.updateMeasurement(entry)
    suspend fun deleteMeasurement(id: Long) = dao.deleteMeasurement(id)
    suspend fun clearMeasurements() = dao.clearMeasurements()

    companion object {
        fun encodeInputs(inputs: Map<String, String>): String =
            inputs.entries.joinToString(separator = ";;") { "${it.key}=${it.value.replace(";", "")}" }

        fun decodeInputs(encoded: String): Map<String, String> {
            if (encoded.isBlank()) return emptyMap()
            return encoded.split(";;").mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else part.substring(0, idx) to part.substring(idx + 1)
            }.toMap()
        }
    }
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val defaultUnit: LengthUnit = LengthUnit.MM,
    val defaultMaterial: MaterialPreset = MaterialPreset.MILD_STEEL,
    val decimals: Int = 2
)

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("fpp_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserSettings {
        val langCode = prefs.getString("lang", AppLanguage.ENGLISH.code) ?: "en"
        val unitCode = prefs.getString("unit", LengthUnit.MM.code) ?: "mm"
        val matId = prefs.getString("material", MaterialPreset.MILD_STEEL.id) ?: MaterialPreset.MILD_STEEL.id
        val decimals = prefs.getInt("decimals", 2).coerceIn(1, 4)
        return UserSettings(
            language = AppLanguage.entries.find { it.code == langCode } ?: AppLanguage.ENGLISH,
            defaultUnit = LengthUnit.entries.find { it.code == unitCode } ?: LengthUnit.MM,
            defaultMaterial = MaterialPreset.entries.find { it.id == matId } ?: MaterialPreset.MILD_STEEL,
            decimals = decimals
        )
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString("lang", lang.code).apply()
        _settings.value = _settings.value.copy(language = lang)
    }

    fun setDefaultUnit(unit: LengthUnit) {
        prefs.edit().putString("unit", unit.code).apply()
        _settings.value = _settings.value.copy(defaultUnit = unit)
    }

    fun setDefaultMaterial(mat: MaterialPreset) {
        prefs.edit().putString("material", mat.id).apply()
        _settings.value = _settings.value.copy(defaultMaterial = mat)
    }

    fun setDecimals(decimals: Int) {
        val clamped = decimals.coerceIn(1, 4)
        prefs.edit().putInt("decimals", clamped).apply()
        _settings.value = _settings.value.copy(decimals = clamped)
    }
}
