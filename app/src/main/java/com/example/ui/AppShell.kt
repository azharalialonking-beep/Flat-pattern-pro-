package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.CalculatorId
import com.example.model.CalcOutput
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.MainTab

private data class NavItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun AppShell(viewModel: AppViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings = remember(settings.language) { AppStrings(settings.language) }
    val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val activeCalc by viewModel.activeCalculator.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val recentIds by viewModel.recentIds.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()

    // Proper system Back navigation
    BackHandler(enabled = activeCalc != null || currentTab != MainTab.HOME) {
        if (activeCalc != null) viewModel.closeCalculator()
        else viewModel.setTab(MainTab.HOME)
    }

    val navItems = remember(strings) {
        listOf(
            NavItem(MainTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
            NavItem(MainTab.CALCULATORS, strings.navCalcs, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
            NavItem(MainTab.DRAWINGS, strings.navDrawings, Icons.Rounded.Architecture, Icons.Outlined.Architecture),
            NavItem(MainTab.FAVORITES, strings.navFavorites, Icons.Rounded.Star, Icons.Outlined.StarOutline),
            NavItem(MainTab.HISTORY, strings.navHistory, Icons.Rounded.History, Icons.Outlined.History),
            NavItem(MainTab.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    FlatPatternProTheme(isUrdu = settings.language.isRtl) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidNavy)
            ) {
                val useRail = maxWidth >= 600.dp

                val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
                    if (activeCalc != null) {
                        val id = activeCalc!!
                        when (id) {
                            CalculatorId.MEASUREMENT -> MeasurementToolScreen(
                                strings = strings,
                                entries = measurements,
                                decimals = settings.decimals,
                                onBack = { viewModel.closeCalculator() },
                                onAddEntry = viewModel::addMeasurement,
                                onUpdateEntry = viewModel::updateMeasurement,
                                onDeleteEntry = viewModel::deleteMeasurement,
                                onClearAll = viewModel::clearMeasurements,
                                modifier = contentMod
                            )
                            CalculatorId.UNIT_CONVERSION -> UnitConverterScreen(
                                strings = strings,
                                decimals = settings.decimals,
                                onBack = { viewModel.closeCalculator() },
                                modifier = contentMod
                            )
                            else -> {
                                val draft = drafts[id] ?: viewModel.ensureDraft(id)
                                val output: CalcOutput = remember(id, draft, settings.decimals) {
                                    viewModel.compute(id, draft)
                                }
                                CalculatorDetailScreen(
                                    id = id,
                                    draft = draft,
                                    output = output,
                                    strings = strings,
                                    isFavorite = favoriteIds.contains(id.id),
                                    onBack = { viewModel.closeCalculator() },
                                    onToggleFavorite = { viewModel.toggleFavorite(id) },
                                    onModeChange = { viewModel.updateDraftMode(id, it) },
                                    onUnitChange = { viewModel.updateDraftUnit(id, it) },
                                    onMaterialChange = { viewModel.updateDraftMaterial(id, it) },
                                    onCustomDensityChange = { viewModel.updateDraftCustomDensity(id, it) },
                                    onInputChange = { k, v -> viewModel.updateDraftInput(id, k, v) },
                                    onReset = { viewModel.resetDraft(id) },
                                    onSave = { res -> viewModel.saveToHistory(id, draft, res) },
                                    modifier = contentMod
                                )
                            }
                        }
                    } else {
                        Crossfade(targetState = currentTab, label = "tab_fade", modifier = contentMod) { tab ->
                            when (tab) {
                                MainTab.HOME -> DashboardScreen(
                                    strings = strings,
                                    searchQuery = searchQuery,
                                    favoriteIds = favoriteIds,
                                    recentIds = recentIds,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onOpenCalculator = viewModel::openCalculator,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onToggleLanguage = {
                                        val next = if (settings.language == AppLanguage.ENGLISH) AppLanguage.URDU else AppLanguage.ENGLISH
                                        viewModel.setLanguage(next)
                                    },
                                    onOpenSettings = { viewModel.setTab(MainTab.SETTINGS) }
                                )
                                MainTab.CALCULATORS -> CalculatorsCatalogScreen(
                                    strings = strings,
                                    favoriteIds = favoriteIds,
                                    onOpenCalculator = viewModel::openCalculator,
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                                MainTab.DRAWINGS -> DrawingsGalleryScreen(
                                    strings = strings,
                                    drafts = drafts,
                                    settings = settings,
                                    onOpenCalculator = viewModel::openCalculator
                                )
                                MainTab.FAVORITES -> FavoritesScreen(
                                    strings = strings,
                                    favoriteIds = favoriteIds,
                                    onOpenCalculator = viewModel::openCalculator,
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                                MainTab.HISTORY -> HistoryScreen(
                                    strings = strings,
                                    history = history,
                                    onLoadItem = viewModel::loadHistoryItem,
                                    onDeleteItem = viewModel::deleteHistoryItem,
                                    onClearAll = viewModel::clearHistory
                                )
                                MainTab.SETTINGS -> SettingsScreen(
                                    strings = strings,
                                    settings = settings,
                                    onLanguageChange = viewModel::setLanguage,
                                    onDefaultUnitChange = viewModel::setDefaultUnit,
                                    onDefaultMaterialChange = viewModel::setDefaultMaterial,
                                    onDecimalsChange = viewModel::setDecimals
                                )
                            }
                        }
                    }
                }

                if (useRail) {
                    Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        if (activeCalc == null) {
                            NavigationRail(containerColor = DeepNavy, contentColor = IceWhite) {
                                Spacer(Modifier.height(12.dp))
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.setTab(item.tab) },
                                        icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = VoidNavy,
                                            selectedTextColor = BlueprintCyan,
                                            indicatorColor = BlueprintCyan,
                                            unselectedIconColor = MutedSlate,
                                            unselectedTextColor = MutedSlate
                                        ),
                                        modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                        mainContent(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Scaffold(
                        containerColor = VoidNavy,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (activeCalc == null) {
                                NavigationBar(
                                    containerColor = DeepNavy,
                                    contentColor = IceWhite,
                                    tonalElevation = 8.dp
                                ) {
                                    navItems.forEach { item ->
                                        val selected = currentTab == item.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.setTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    item.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = VoidNavy,
                                                selectedTextColor = BlueprintCyan,
                                                indicatorColor = BlueprintCyan,
                                                unselectedIconColor = MutedSlate,
                                                unselectedTextColor = MutedSlate
                                            ),
                                            modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        mainContent(Modifier.fillMaxSize().padding(innerPadding))
                    }
                }
            }
        }
    }
}
