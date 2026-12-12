package com.mipresion.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mipresion.app.data.repository.MeasurementRepository
import com.mipresion.app.data.repository.SettingsRepository
import com.mipresion.app.export.MedicalReportPdfGenerator

class MainViewModelFactory(
    private val measurementRepository: MeasurementRepository,
    private val settingsRepository: SettingsRepository,
    private val pdfGenerator: MedicalReportPdfGenerator
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(
                measurementRepository = measurementRepository,
                settingsRepository = settingsRepository,
                pdfGenerator = pdfGenerator
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
