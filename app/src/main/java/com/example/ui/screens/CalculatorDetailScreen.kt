package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculations.EngineeringDispatcher
import com.example.drawings.InteractiveDrawingViewer
import com.example.i18n.AppStrings
import com.example.model.*
import com.example.pdf.PdfReportGenerator
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CalcDraft

@Composable
fun CalculatorDetailScreen(
    id: CalculatorId,
    draft: CalcDraft,
    output: CalcOutput,
    strings: AppStrings,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onModeChange: (String) -> Unit,
    onUnitChange: (LengthUnit) -> Unit,
    onMaterialChange: (MaterialPreset) -> Unit,
    onCustomDensityChange: (String) -> Unit,
    onInputChange: (String, String) -> Unit,
    onReset: () -> Unit,
    onSave: (CalcSuccess) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config = remember(id) { EngineeringDispatcher.configFor(id) }
    val fields = remember(id, draft.mode) { config.fieldsByMode(draft.mode) }
    val calcText = strings.calcText(id)
    val visual = visualForCalculator(id)
    var showFormulas by remember { mutableStateOf(true) }
    var showCoords by remember { mutableStateOf(true) }

    val successData = (output as? CalcOutput.Success)?.data

    Column(modifier = modifier.fillMaxSize().background(VoidNavy)) {
        // Branded Top Bar
        Surface(color = DeepNavy, tonalElevation = 4.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("calc_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = IceWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                        Text(calcText.title, style = MaterialTheme.typography.titleLarge, color = IceWhite, maxLines = 1)
                    }
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("calc_fav_toggle")) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (isFavorite) strings.favoriteRemove else strings.favoriteAdd,
                            tint = if (isFavorite) PrecisionAmber else SilverText
                        )
                    }
                    IconButton(onClick = onReset, modifier = Modifier.testTag("calc_reset_btn")) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetInputs, tint = SilverText)
                    }
                }
                HorizontalDivider(color = CardBorderNavy)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode / Sub-type Selector
            if (config.modes.size > 1) {
                item {
                    Text(strings.modeLabel, style = MaterialTheme.typography.labelLarge, color = SilverText)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(config.modes) { modeOpt ->
                            val selected = draft.mode == modeOpt.code
                            FilterChip(
                                selected = selected,
                                onClick = { onModeChange(modeOpt.code) },
                                label = { Text(if (strings.isUrdu) modeOpt.labelUr else modeOpt.labelEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = visual.accent.copy(alpha = 0.22f),
                                    selectedLabelColor = visual.accent,
                                    containerColor = SlateNavy,
                                    labelColor = SilverText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = CardBorderNavy,
                                    selectedBorderColor = visual.accent
                                ),
                                modifier = Modifier.testTag("mode_${modeOpt.code}")
                            )
                        }
                    }
                }
            }

            // Unit & Material Bar
            item {
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Text(strings.unitLabel, style = MaterialTheme.typography.labelLarge, color = SilverText)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LengthUnit.entries) { u ->
                            val selected = draft.unit == u
                            FilterChip(
                                selected = selected,
                                onClick = { onUnitChange(u) },
                                label = { Text(u.code, fontFamily = JetBrainsMonoFontFamily) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BlueprintCyan.copy(alpha = 0.24f),
                                    selectedLabelColor = BlueprintCyan,
                                    containerColor = DeepNavy,
                                    labelColor = MutedSlate
                                ),
                                modifier = Modifier.testTag("unit_${u.code}")
                            )
                        }
                    }

                    if (config.showMaterial) {
                        Spacer(Modifier.height(10.dp))
                        Text(strings.materialLabel, style = MaterialTheme.typography.labelLarge, color = SilverText)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MaterialPreset.entries) { mat ->
                                val selected = draft.material == mat
                                FilterChip(
                                    selected = selected,
                                    onClick = { onMaterialChange(mat) },
                                    label = { Text(if (strings.isUrdu) mat.nameUr else mat.nameEn, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SteelBlue.copy(alpha = 0.25f),
                                        selectedLabelColor = IceWhite,
                                        containerColor = DeepNavy,
                                        labelColor = MutedSlate
                                    )
                                )
                            }
                        }
                        if (draft.material == MaterialPreset.CUSTOM) {
                            Spacer(Modifier.height(8.dp))
                            EngineeringInputField(
                                label = strings.densityLabel,
                                value = draft.customDensity,
                                onValueChange = onCustomDensityChange,
                                unitSuffix = "kg/m³",
                                testTag = "input_custom_density"
                            )
                        }
                    }
                }
            }

            // Inputs Card
            item {
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = visual.accent, modifier = Modifier.size(18.dp))
                        Text(strings.inputsTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    }
                    Spacer(Modifier.height(12.dp))
                    val rows = fields.chunked(2)
                    rows.forEachIndexed { idx, pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { field ->
                                val suffix = field.unitSuffix ?: if (field.isDimension) draft.unit.code else ""
                                EngineeringInputField(
                                    label = if (strings.isUrdu) field.labelUr else field.labelEn,
                                    value = draft.inputs[field.key].orEmpty(),
                                    onValueChange = { onInputChange(field.key, it) },
                                    unitSuffix = suffix,
                                    isInteger = field.isInteger,
                                    optionalTag = if (field.optional) strings.optionalTag else null,
                                    modifier = Modifier.weight(1f),
                                    testTag = "input_${field.key}"
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                        if (idx < rows.lastIndex) Spacer(Modifier.height(10.dp))
                    }
                }
            }

            // Validation Error Banner
            if (output is CalcOutput.Error) {
                item {
                    GlassCard(accentBorder = AlertRose.copy(alpha = 0.7f), contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AlertRose)
                            Text(
                                text = if (strings.isUrdu) output.messageUr else output.messageEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IceWhite
                            )
                        }
                    }
                }
            }

            // Calculated Results
            if (successData != null) {
                item {
                    GlassCard(accentBorder = visual.accent.copy(alpha = 0.55f), contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = BlueprintCyan, modifier = Modifier.size(18.dp))
                                Text(strings.resultsTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                            }
                            StatusPill(
                                text = if (successData.isExactOverall) strings.exactBadge else strings.approxBadge,
                                color = if (successData.isExactOverall) VerifiedEmerald else PrecisionAmber
                            )
                        }
                        Spacer(Modifier.height(10.dp))

                        // Highlight primary metrics
                        val primaries = successData.results.filter { it.isPrimary }
                        if (primaries.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                primaries.chunked(2).forEach { pair ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { res ->
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(DeepNavy)
                                                    .border(1.dp, BlueprintCyan.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                                                    .padding(10.dp)
                                            ) {
                                                Text(
                                                    text = if (strings.isUrdu) res.labelUr else res.labelEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedSlate,
                                                    maxLines = 1
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = res.value,
                                                        style = MaterialTheme.typography.titleLarge.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = BlueprintCyan
                                                    )
                                                    if (res.unit.isNotEmpty()) {
                                                        Text(res.unit, style = MaterialTheme.typography.labelSmall, color = SilverText, modifier = Modifier.padding(bottom = 2.dp))
                                                    }
                                                }
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        // Remaining detail results
                        val secondary = successData.results.filter { !it.isPrimary }
                        secondary.forEachIndexed { idx, res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (strings.isUrdu) res.labelUr else res.labelEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverText,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${res.value} ${res.unit}".trim(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = IceWhite
                                )
                            }
                            if (idx < secondary.lastIndex) HorizontalDivider(color = CardBorderNavy.copy(alpha = 0.6f))
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (successData.isExactOverall) strings.exactNote else strings.approxNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }

                // Live 2D Technical Drawing
                successData.drawingSpec?.let { spec ->
                    item {
                        InteractiveDrawingViewer(
                            spec = spec,
                            strings = strings,
                            height = 290.dp,
                            onExportPdf = {
                                val res = PdfReportGenerator.generateAndShare(context, successData)
                                val msg = if (res.isSuccess) strings.pdfReadyToast else strings.pdfExportError
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

                // Coordinate Table
                successData.coordinateTable?.let { table ->
                    item {
                        GlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (strings.isUrdu) table.titleUr else table.titleEn, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                                IconButton(onClick = { showCoords = !showCoords }) {
                                    Icon(if (showCoords) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = BlueprintCyan)
                                }
                            }
                            AnimatedVisibility(visible = showCoords) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(DeepNavy).padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text("#", style = MaterialTheme.typography.labelSmall, color = BlueprintCyan, modifier = Modifier.weight(0.7f))
                                        Text(table.header1, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan, modifier = Modifier.weight(1f))
                                        Text(table.header2, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan, modifier = Modifier.weight(1f))
                                        if (table.header3.isNotEmpty()) {
                                            Text(table.header3, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan, modifier = Modifier.weight(1f))
                                        }
                                    }
                                    table.rows.forEachIndexed { idx, row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (idx % 2 == 1) DeepNavy.copy(alpha = 0.45f) else androidx.compose.ui.graphics.Color.Transparent)
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            Text(row.indexLabel, style = MaterialTheme.typography.labelSmall, color = PrecisionAmber, modifier = Modifier.weight(0.7f))
                                            Text(row.col1, style = MaterialTheme.typography.labelSmall, color = IceWhite, modifier = Modifier.weight(1f))
                                            Text(row.col2, style = MaterialTheme.typography.labelSmall, color = IceWhite, modifier = Modifier.weight(1f))
                                            if (table.header3.isNotEmpty()) {
                                                Text(row.col3, style = MaterialTheme.typography.labelSmall, color = SilverText, modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Formulas & Calculation Steps
                item {
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Functions, contentDescription = null, tint = PrecisionAmber, modifier = Modifier.size(18.dp))
                                Text(strings.formulasTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                            }
                            IconButton(onClick = { showFormulas = !showFormulas }) {
                                Icon(if (showFormulas) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = BlueprintCyan)
                            }
                        }
                        AnimatedVisibility(visible = showFormulas) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                                successData.steps.forEach { step ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DeepNavy)
                                            .padding(10.dp)
                                    ) {
                                        Text(if (strings.isUrdu) step.titleUr else step.titleEn, style = MaterialTheme.typography.labelLarge, color = SilverText)
                                        Text(step.formula, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = BlueprintCyan)
                                        Text("${step.substitution} = ${step.result}", style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
                                    }
                                }
                                val note = if (strings.isUrdu) successData.notesUr else successData.notesEn
                                if (!note.isNullOrBlank()) {
                                    Text("${strings.notesTitle}: $note", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }

        // Bottom Action Bar: Save Offline & Export PDF
        if (successData != null) {
            Surface(color = DeepNavy, tonalElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSave(successData)
                            Toast.makeText(context, strings.savedToast, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("calc_save_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BlueprintCyan)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = BlueprintCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveCalc, color = BlueprintCyan)
                    }
                    Button(
                        onClick = {
                            val res = PdfReportGenerator.generateAndShare(context, successData)
                            val msg = if (res.isSuccess) strings.pdfReadyToast else strings.pdfExportError
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1.25f).height(48.dp).testTag("calc_export_pdf_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SteelBlue, contentColor = VoidNavy)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportPdf, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
