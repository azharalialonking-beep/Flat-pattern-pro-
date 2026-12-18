package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculations.EngineeringDispatcher
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.UserSettings
import com.example.drawings.InteractiveDrawingViewer
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.*
import com.example.pdf.PdfReportGenerator
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CalcDraft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CalculatorsCatalogScreen(
    strings: AppStrings,
    favoriteIds: Set<String>,
    onOpenCalculator: (CalculatorId) -> Unit,
    onToggleFavorite: (CalculatorId) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGroup by remember { mutableStateOf(CalcGroup.ALL) }
    val filtered = remember(selectedGroup) {
        if (selectedGroup == CalcGroup.ALL) CalculatorId.entries
        else CalculatorId.entries.filter { it.group == selectedGroup }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VoidNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
            Text(strings.allCategoriesTitle, style = MaterialTheme.typography.headlineMedium, color = IceWhite)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CalcGroup.entries) { grp ->
                    FilterChip(
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = grp },
                        label = { Text(if (strings.isUrdu) grp.labelUr else grp.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BlueprintCyan.copy(alpha = 0.24f),
                            selectedLabelColor = BlueprintCyan,
                            containerColor = SlateNavy,
                            labelColor = SilverText
                        )
                    )
                }
            }
        }
        val rows = filtered.chunked(2)
        items(rows.size) { i ->
            val pair = rows[i]
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { id ->
                    CalculatorCategoryCard(
                        id = id,
                        strings = strings,
                        isFavorite = favoriteIds.contains(id.id),
                        onOpen = { onOpenCalculator(id) },
                        onToggleFavorite = { onToggleFavorite(id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun DrawingsGalleryScreen(
    strings: AppStrings,
    drafts: Map<CalculatorId, CalcDraft>,
    settings: UserSettings,
    onOpenCalculator: (CalculatorId) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val drawingIds = remember { CalculatorId.entries.filter { it.hasDrawing } }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VoidNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
            Text(strings.drawingsTitle, style = MaterialTheme.typography.headlineMedium, color = IceWhite)
            Spacer(Modifier.height(4.dp))
            Text(strings.drawingsSubtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        }

        items(drawingIds, key = { it.id }) { id ->
            val draft = drafts[id] ?: run {
                val cfg = EngineeringDispatcher.configFor(id)
                val m = cfg.modes.firstOrNull()?.code ?: id.id
                CalcDraft(
                    mode = m,
                    unit = settings.defaultUnit,
                    material = settings.defaultMaterial,
                    inputs = EngineeringDispatcher.defaultInputs(id, m)
                )
            }
            val output = remember(draft, settings.decimals) {
                EngineeringDispatcher.calculate(id, draft.inputs, draft.mode, draft.unit, draft.material, draft.customDensity, settings.decimals)
            }
            val success = (output as? CalcOutput.Success)?.data
            val spec = success?.drawingSpec
            if (spec != null) {
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.calcText(id).title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                            Text(if (strings.isUrdu) success.modeLabelUr else success.modeLabelEn, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                        }
                        TextButton(onClick = { onOpenCalculator(id) }) {
                            Text(strings.openCalculator, color = BlueprintCyan)
                        }
                    }
                    InteractiveDrawingViewer(
                        spec = spec,
                        strings = strings,
                        height = 220.dp,
                        onExportPdf = {
                            val r = PdfReportGenerator.generateAndShare(context, success)
                            Toast.makeText(context, if (r.isSuccess) strings.pdfReadyToast else strings.pdfExportError, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    strings: AppStrings,
    favoriteIds: Set<String>,
    onOpenCalculator: (CalculatorId) -> Unit,
    onToggleFavorite: (CalculatorId) -> Unit,
    modifier: Modifier = Modifier
) {
    val favList = remember(favoriteIds) { CalculatorId.entries.filter { favoriteIds.contains(it.id) } }
    LazyColumn(
        modifier = modifier.fillMaxSize().background(VoidNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = PrecisionAmber)
            Text(strings.favoritesTitle, style = MaterialTheme.typography.headlineMedium, color = IceWhite)
        }
        if (favList.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Rounded.StarOutline, strings.emptyFavoritesTitle, strings.emptyFavoritesBody)
            }
        } else {
            val rows = favList.chunked(2)
            items(rows.size) { i ->
                val pair = rows[i]
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { id ->
                        CalculatorCategoryCard(
                            id = id,
                            strings = strings,
                            isFavorite = true,
                            onOpen = { onOpenCalculator(id) },
                            onToggleFavorite = { onToggleFavorite(id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    strings: AppStrings,
    history: List<CalculationHistoryEntity>,
    onLoadItem: (CalculationHistoryEntity) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmClear by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VoidNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                    Text(strings.navHistory, style = MaterialTheme.typography.headlineMedium, color = IceWhite)
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = { confirmClear = true }, modifier = Modifier.testTag("history_clear_btn")) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = AlertRose, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.clearAll, color = AlertRose)
                    }
                }
            }
        }
        if (history.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Rounded.History, strings.emptyHistoryTitle, strings.emptyHistoryBody)
            }
        } else {
            items(history, key = { it.id }) { item ->
                val calcId = CalculatorId.fromId(item.calculatorId)
                val visual = visualForCalculator(calcId)
                GlassCard(onClick = { onLoadItem(item) }, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(visual.icon, contentDescription = null, tint = visual.accent, modifier = Modifier.size(18.dp))
                                Text(if (strings.isUrdu) item.titleUr else item.titleEn, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.inputSummaryText, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                item.primaryResultText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                color = BlueprintCyan
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(dateFmt.format(Date(item.timestamp)), style = MaterialTheme.typography.labelSmall, color = SubtleSlate)
                        }
                        IconButton(onClick = { onDeleteItem(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = AlertRose)
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = SlateNavy,
            title = { Text(strings.confirmClearTitle, color = IceWhite) },
            text = { Text(strings.confirmClearBody, color = SilverText) },
            confirmButton = {
                Button(
                    onClick = { onClearAll(); confirmClear = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRose, contentColor = IceWhite)
                ) { Text(strings.clearAll) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    strings: AppStrings,
    settings: UserSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onDefaultUnitChange: (LengthUnit) -> Unit,
    onDefaultMaterialChange: (MaterialPreset) -> Unit,
    onDecimalsChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().background(VoidNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium, color = IceWhite)
        }

        // Language Selection (EN / UR RTL)
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = BlueprintCyan)
                    Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                }
                Spacer(Modifier.height(4.dp))
                Text(strings.languageDesc, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = settings.language == lang
                        Surface(
                            onClick = { onLanguageChange(lang) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) BlueprintCyan.copy(alpha = 0.22f) else DeepNavy,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) BlueprintCyan else CardBorderNavy),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("lang_option_${lang.code}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (lang == AppLanguage.URDU) "اردو (RTL)" else "English (LTR)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) BlueprintCyan else IceWhite
                                )
                            }
                        }
                    }
                }
            }
        }

        // Default Length Unit
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(strings.defaultUnitTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LengthUnit.entries) { u ->
                        FilterChip(
                            selected = settings.defaultUnit == u,
                            onClick = { onDefaultUnitChange(u) },
                            label = { Text(u.code, fontFamily = JetBrainsMonoFontFamily) }
                        )
                    }
                }
            }
        }

        // Default Material
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(strings.defaultMaterialTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MaterialPreset.entries.filter { it != MaterialPreset.CUSTOM }) { m ->
                        FilterChip(
                            selected = settings.defaultMaterial == m,
                            onClick = { onDefaultMaterialChange(m) },
                            label = { Text(if (strings.isUrdu) m.nameUr else m.nameEn) }
                        )
                    }
                }
            }
        }

        // Decimal Precision
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(strings.precisionTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Spacer(Modifier.height(4.dp))
                Text("${settings.decimals} ${strings.precisionDigits}", style = MaterialTheme.typography.bodySmall, color = BlueprintCyan)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..4).forEach { d ->
                        FilterChip(
                            selected = settings.decimals == d,
                            onClick = { onDecimalsChange(d) },
                            label = { Text(".$d", fontFamily = JetBrainsMonoFontFamily) }
                        )
                    }
                }
            }
        }

        // Offline Database Status
        item {
            GlassCard(accentBorder = VerifiedEmerald.copy(alpha = 0.45f), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = VerifiedEmerald)
                    Column {
                        Text(strings.storageStatusTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        Text(strings.storageStatusBody, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                }
            }
        }

        // About Brand Card
        item {
            GlassCard(accentBorder = BlueprintCyan.copy(alpha = 0.4f), contentPadding = PaddingValues(16.dp)) {
                StatusPill(strings.brandOwner, BlueprintCyan, Icons.Rounded.Verified)
                Spacer(Modifier.height(8.dp))
                Text(strings.aboutTitle, style = MaterialTheme.typography.titleLarge, color = IceWhite)
                Spacer(Modifier.height(6.dp))
                Text(strings.aboutDesc, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                Spacer(Modifier.height(8.dp))
                Text(strings.versionLabel, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            }
        }
    }
}
