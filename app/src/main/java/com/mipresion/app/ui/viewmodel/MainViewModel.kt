package com.mipresion.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mipresion.app.data.repository.MeasurementRepository
import com.mipresion.app.data.repository.SettingsRepository
import com.mipresion.app.domain.logic.BloodPressureClassifier
import com.mipresion.app.domain.logic.StatsCalculator
import com.mipresion.app.domain.model.BloodPressureCategory
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.DayPeriod
import com.mipresion.app.domain.model.PressureStats
import com.mipresion.app.domain.model.ReminderSettings
import com.mipresion.app.domain.model.ThresholdSettings
import com.mipresion.app.export.MedicalReportPdfGenerator
import com.mipresion.app.export.ShareHelper
import com.mipresion.app.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ChartPeriod(val label: String, val days: Int?) {
    DAYS_7("7 días", 7),
    DAYS_30("30 días", 30),
    DAYS_90("90 días", 90),
    ALL("Todo", null)
}

data class SavedFeedback(
    val systolic: Int,
    val diastolic: Int,
    val category: BloodPressureCategory,
    val isEdit: Boolean
)

data class MainUiState(
    val measurements: List<BloodPressureMeasurement> = emptyList(),
    val thresholds: ThresholdSettings = ThresholdSettings(),
    val reminders: ReminderSettings = ReminderSettings(),
    val stats: PressureStats = PressureStats(),
    val selectedChartPeriod: ChartPeriod = ChartPeriod.DAYS_30,
    val lastSavedFeedback: SavedFeedback? = null
)

class MainViewModel(
    private val measurementRepository: MeasurementRepository,
    private val settingsRepository: SettingsRepository,
    private val pdfGenerator: MedicalReportPdfGenerator
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(ChartPeriod.DAYS_30)
    private val savedFeedback = MutableStateFlow<SavedFeedback?>(null)

    val uiState: StateFlow<MainUiState> = combine(
        measurementRepository.observeAll(),
        settingsRepository.thresholdsFlow,
        settingsRepository.remindersFlow,
        selectedPeriod,
        savedFeedback
    ) { measurements, thresholds, reminders, period, feedback ->
        MainUiState(
            measurements = measurements,
            thresholds = thresholds,
            reminders = reminders,
            stats = StatsCalculator.calculate(measurements, thresholds),
            selectedChartPeriod = period,
            lastSavedFeedback = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun saveMeasurement(
        id: Long,
        systolic: Int,
        diastolic: Int,
        timestampMillis: Long,
        dayPeriod: DayPeriod,
        notes: String
    ) {
        viewModelScope.launch {
            val measurement = BloodPressureMeasurement(
                id = id,
                systolic = systolic,
                diastolic = diastolic,
                timestampMillis = timestampMillis,
                dayPeriod = dayPeriod,
                notes = notes.trim()
            )
            measurementRepository.save(measurement)
            val category = BloodPressureClassifier.classify(
                systolic = systolic,
                diastolic = diastolic,
                thresholds = uiState.value.thresholds
            )
            savedFeedback.value = SavedFeedback(
                systolic = systolic,
                diastolic = diastolic,
                category = category,
                isEdit = id != 0L
            )
        }
    }

    fun dismissSavedFeedback() {
        savedFeedback.value = null
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            measurementRepository.deleteById(id)
        }
    }

    fun selectChartPeriod(period: ChartPeriod) {
        selectedPeriod.value = period
    }

    fun updateThresholds(settings: ThresholdSettings) {
        if (!settings.isValid()) return
        viewModelScope.launch {
            settingsRepository.saveThresholds(settings)
        }
    }

    fun resetThresholds() {
        viewModelScope.launch {
            settingsRepository.saveThresholds(ThresholdSettings())
        }
    }

    fun updateReminders(context: Context, settings: ReminderSettings) {
        viewModelScope.launch {
            settingsRepository.saveReminders(settings)
            ReminderScheduler.syncReminders(context.applicationContext, settings)
        }
    }

    fun generateAndSharePdf(
        context: Context,
        startMillis: Long,
        endMillis: Long,
        onEmpty: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val items = withContext(Dispatchers.IO) {
                    measurementRepository.getInDateRange(startMillis, endMillis)
                }
                if (items.isEmpty()) {
                    onEmpty()
                    return@launch
                }
                val file: File = withContext(Dispatchers.IO) {
                    pdfGenerator.generatePdf(
                        measurements = items,
                        startMillis = startMillis,
                        endMillis = endMillis,
                        thresholds = uiState.value.thresholds
                    )
                }
                ShareHelper.sharePdf(context, file)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "No se pudo generar el PDF.")
            }
        }
    }

    fun shareTextSummary(
        context: Context,
        startMillis: Long,
        endMillis: Long,
        onEmpty: () -> Unit
    ) {
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) {
                measurementRepository.getInDateRange(startMillis, endMillis)
            }
            if (items.isEmpty()) {
                onEmpty()
                return@launch
            }
            val summary = ShareHelper.buildTextSummary(
                measurements = items,
                startMillis = startMillis,
                endMillis = endMillis,
                thresholds = uiState.value.thresholds
            )
            ShareHelper.shareTextSummary(context, summary)
        }
    }
}
