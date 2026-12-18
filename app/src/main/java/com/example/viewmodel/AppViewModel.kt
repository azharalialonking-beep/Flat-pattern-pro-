package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.calculations.EngineeringDispatcher
import com.example.calculations.UnitMath
import com.example.data.local.*
import com.example.i18n.AppLanguage
import com.example.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class MainTab { HOME, CALCULATORS, DRAWINGS, FAVORITES, HISTORY, SETTINGS }

data class CalcDraft(
    val mode: String,
    val unit: LengthUnit,
    val material: MaterialPreset,
    val customDensity: String = "7850",
    val inputs: Map<String, String>
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repo = AppRepository(db.flatPatternDao())
    private val settingsRepo = SettingsRepository(application)

    val settings: StateFlow<UserSettings> = settingsRepo.settings

    val favoriteIds: StateFlow<Set<String>> = repo.favorites
        .map { list -> list.map { it.calculatorId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val recentIds: StateFlow<List<CalculatorId>> = repo.recents
        .map { list -> list.mapNotNull { r -> CalculatorId.entries.find { it.id == r.calculatorId } } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<CalculationHistoryEntity>> = repo.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val measurements: StateFlow<List<MeasurementEntryEntity>> = repo.measurements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _activeCalculator = MutableStateFlow<CalculatorId?>(null)
    val activeCalculator: StateFlow<CalculatorId?> = _activeCalculator.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _drafts = MutableStateFlow<Map<CalculatorId, CalcDraft>>(emptyMap())
    val drafts: StateFlow<Map<CalculatorId, CalcDraft>> = _drafts.asStateFlow()

    fun setTab(tab: MainTab) {
        _activeCalculator.value = null
        _currentTab.value = tab
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun openCalculator(id: CalculatorId) {
        ensureDraft(id)
        _activeCalculator.value = id
        viewModelScope.launch { repo.recordRecent(id.id) }
    }

    fun closeCalculator() {
        _activeCalculator.value = null
    }

    fun ensureDraft(id: CalculatorId): CalcDraft {
        val existing = _drafts.value[id]
        if (existing != null) return existing
        val cfg = EngineeringDispatcher.configFor(id)
        val defaultMode = cfg.modes.firstOrNull()?.code ?: id.id
        val created = CalcDraft(
            mode = defaultMode,
            unit = settings.value.defaultUnit,
            material = settings.value.defaultMaterial,
            customDensity = settings.value.defaultMaterial.densityKgPerM3.toInt().toString(),
            inputs = EngineeringDispatcher.defaultInputs(id, defaultMode)
        )
        _drafts.value = _drafts.value + (id to created)
        return created
    }

    fun updateDraftMode(id: CalculatorId, newMode: String) {
        val cur = ensureDraft(id)
        val newDefaults = EngineeringDispatcher.defaultInputs(id, newMode)
        // Preserve already entered matching keys
        val merged = newDefaults.toMutableMap()
        cur.inputs.forEach { (k, v) ->
            if (merged.containsKey(k) && v.isNotBlank()) merged[k] = v
        }
        _drafts.value = _drafts.value + (id to cur.copy(mode = newMode, inputs = merged))
    }

    fun updateDraftUnit(id: CalculatorId, newUnit: LengthUnit) {
        val cur = ensureDraft(id)
        _drafts.value = _drafts.value + (id to cur.copy(unit = newUnit))
    }

    fun updateDraftMaterial(id: CalculatorId, mat: MaterialPreset) {
        val cur = ensureDraft(id)
        _drafts.value = _drafts.value + (id to cur.copy(material = mat))
    }

    fun updateDraftCustomDensity(id: CalculatorId, density: String) {
        val cur = ensureDraft(id)
        _drafts.value = _drafts.value + (id to cur.copy(customDensity = density))
    }

    fun updateDraftInput(id: CalculatorId, key: String, value: String) {
        val cur = ensureDraft(id)
        _drafts.value = _drafts.value + (id to cur.copy(inputs = cur.inputs + (key to value)))
    }

    fun resetDraft(id: CalculatorId) {
        val cur = ensureDraft(id)
        _drafts.value = _drafts.value + (
            id to cur.copy(inputs = EngineeringDispatcher.defaultInputs(id, cur.mode))
        )
    }

    fun compute(id: CalculatorId, draft: CalcDraft): CalcOutput {
        return EngineeringDispatcher.calculate(
            id = id,
            inputs = draft.inputs,
            mode = draft.mode,
            unit = draft.unit,
            material = draft.material,
            customDensity = draft.customDensity,
            decimals = settings.value.decimals
        )
    }

    fun toggleFavorite(id: CalculatorId) {
        val isFav = favoriteIds.value.contains(id.id)
        viewModelScope.launch { repo.toggleFavorite(id.id, isFav) }
    }

    fun saveToHistory(id: CalculatorId, draft: CalcDraft, result: CalcSuccess) {
        val inputSummary = result.inputSummary.take(4).joinToString(" • ") { "${it.first}: ${it.second}" }
        val primary = result.results.firstOrNull { it.isPrimary } ?: result.results.firstOrNull()
        val primaryStr = if (primary != null) "${primary.labelEn}: ${primary.value} ${primary.unit}".trim() else ""
        viewModelScope.launch {
            repo.saveHistory(
                CalculationHistoryEntity(
                    calculatorId = id.id,
                    mode = draft.mode,
                    unitCode = draft.unit.code,
                    materialId = draft.material.id,
                    customDensity = draft.customDensity,
                    titleEn = "${result.titleEn} (${result.modeLabelEn})",
                    titleUr = "${result.titleUr} (${result.modeLabelUr})",
                    inputSummaryText = inputSummary,
                    primaryResultText = primaryStr,
                    inputsEncoded = AppRepository.encodeInputs(draft.inputs)
                )
            )
        }
    }

    fun loadHistoryItem(item: CalculationHistoryEntity) {
        val id = CalculatorId.fromId(item.calculatorId)
        val unit = LengthUnit.entries.find { it.code == item.unitCode } ?: LengthUnit.MM
        val mat = MaterialPreset.entries.find { it.id == item.materialId } ?: MaterialPreset.MILD_STEEL
        val inputs = AppRepository.decodeInputs(item.inputsEncoded)
        _drafts.value = _drafts.value + (
            id to CalcDraft(
                mode = item.mode,
                unit = unit,
                material = mat,
                customDensity = item.customDensity,
                inputs = if (inputs.isNotEmpty()) inputs else EngineeringDispatcher.defaultInputs(id, item.mode)
            )
        )
        openCalculator(id)
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repo.deleteHistory(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repo.clearHistory() }
    }

    // Measurement Tool persistence
    fun addMeasurement(operator: String, rawLabel: String, valueMm: Double, note: String) {
        viewModelScope.launch {
            repo.addMeasurement(MeasurementEntryEntity(operator = operator, rawLabel = rawLabel, valueMm = valueMm, note = note))
        }
    }

    fun updateMeasurement(entry: MeasurementEntryEntity) {
        viewModelScope.launch { repo.updateMeasurement(entry) }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch { repo.deleteMeasurement(id) }
    }

    fun clearMeasurements() {
        viewModelScope.launch { repo.clearMeasurements() }
    }

    // Settings
    fun setLanguage(lang: AppLanguage) = settingsRepo.setLanguage(lang)
    fun setDefaultUnit(unit: LengthUnit) = settingsRepo.setDefaultUnit(unit)
    fun setDefaultMaterial(mat: MaterialPreset) = settingsRepo.setDefaultMaterial(mat)
    fun setDecimals(d: Int) = settingsRepo.setDecimals(d)
}

fun calculateRunningTotalMm(entries: List<MeasurementEntryEntity>): Double {
    if (entries.isEmpty()) return 0.0
    var total = entries.first().valueMm
    for (i in 1 until entries.size) {
        val e = entries[i]
        total = when (e.operator) {
            "+" -> total + e.valueMm
            "-" -> total - e.valueMm
            "*" -> total * e.valueMm
            "/" -> if (kotlin.math.abs(e.valueMm) > 1e-9) total / e.valueMm else total
            else -> total + e.valueMm
        }
    }
    return total
}

fun parseFeetInchesToMm(feetRaw: String, inchesRaw: String): Double? {
    val ft = UnitMath.parseNonNegative(feetRaw.ifBlank { "0" }) ?: return null
    val inch = UnitMath.parseNonNegative(inchesRaw.ifBlank { "0" }) ?: return null
    return ft * 304.8 + inch * 25.4
}
