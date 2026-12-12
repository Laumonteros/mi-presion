package com.mipresion.app.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.ui.components.MeasurementDialog
import com.mipresion.app.ui.screens.ChartsScreen
import com.mipresion.app.ui.screens.ExportSettingsScreen
import com.mipresion.app.ui.screens.HomeHistoryScreen
import com.mipresion.app.ui.viewmodel.MainViewModel

private enum class AppTab(
    val route: String,
    val label: String,
    val title: String,
    val icon: ImageVector
) {
    HOME("home", "Inicio", "Mi Presión", Icons.Rounded.Home),
    CHARTS("charts", "Gráficos", "Gráficos", Icons.AutoMirrored.Rounded.ShowChart),
    EXPORT("export", "Exportar", "Exportar y Ajustes", Icons.Rounded.PictureAsPdf)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppTab.HOME.route
    val currentTab = AppTab.entries.firstOrNull { it.route == currentRoute } ?: AppTab.HOME

    var showMeasurementDialog by remember { mutableStateOf(false) }
    var editingMeasurement by remember { mutableStateOf<BloodPressureMeasurement?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentTab.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelLarge) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppTab.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppTab.HOME.route) {
                HomeHistoryScreen(
                    uiState = uiState,
                    onAddClick = {
                        editingMeasurement = null
                        showMeasurementDialog = true
                    },
                    onEditClick = { measurement ->
                        editingMeasurement = measurement
                        showMeasurementDialog = true
                    },
                    onDeleteConfirm = { id ->
                        viewModel.deleteMeasurement(id)
                    },
                    onDismissFeedback = {
                        viewModel.dismissSavedFeedback()
                    }
                )
            }

            composable(AppTab.CHARTS.route) {
                ChartsScreen(
                    uiState = uiState,
                    onSelectPeriod = { period -> viewModel.selectChartPeriod(period) }
                )
            }

            composable(AppTab.EXPORT.route) {
                ExportSettingsScreen(
                    uiState = uiState,
                    onExportPdf = { startMillis, endMillis ->
                        viewModel.generateAndSharePdf(
                            context = context,
                            startMillis = startMillis,
                            endMillis = endMillis,
                            onEmpty = {
                                Toast.makeText(
                                    context,
                                    "No hay mediciones en el rango elegido.",
                                    Toast.LENGTH_LONG
                                ).show()
                            },
                            onError = { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onShareText = { startMillis, endMillis ->
                        viewModel.shareTextSummary(
                            context = context,
                            startMillis = startMillis,
                            endMillis = endMillis,
                            onEmpty = {
                                Toast.makeText(
                                    context,
                                    "No hay mediciones en el rango elegido.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    },
                    onUpdateReminders = { settings ->
                        viewModel.updateReminders(context, settings)
                    },
                    onUpdateThresholds = { settings ->
                        viewModel.updateThresholds(settings)
                    },
                    onResetThresholds = {
                        viewModel.resetThresholds()
                    }
                )
            }
        }
    }

    if (showMeasurementDialog) {
        MeasurementDialog(
            initialMeasurement = editingMeasurement,
            thresholds = uiState.thresholds,
            onDismiss = { showMeasurementDialog = false },
            onSave = { id, systolic, diastolic, timestampMillis, dayPeriod, notes ->
                viewModel.saveMeasurement(
                    id = id,
                    systolic = systolic,
                    diastolic = diastolic,
                    timestampMillis = timestampMillis,
                    dayPeriod = dayPeriod,
                    notes = notes
                )
                showMeasurementDialog = false
            }
        )
    }
}
