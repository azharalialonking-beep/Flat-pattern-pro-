package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculations.UnitMath
import com.example.data.local.MeasurementEntryEntity
import com.example.i18n.AppStrings
import com.example.model.LengthUnit
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.calculateRunningTotalMm
import com.example.viewmodel.parseFeetInchesToMm

private enum class MeasInputUnit(val code: String, val label: String) {
    MM("mm", "mm"), CM("cm", "cm"), M("m", "m"), IN("in", "in"), FT("ft", "ft"), FT_IN("ft-in", "ft & in")
}

@Composable
fun MeasurementToolScreen(
    strings: AppStrings,
    entries: List<MeasurementEntryEntity>,
    decimals: Int,
    onBack: () -> Unit,
    onAddEntry: (operator: String, rawLabel: String, valueMm: Double, note: String) -> Unit,
    onUpdateEntry: (MeasurementEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputUnit by remember { mutableStateOf(MeasInputUnit.MM) }
    var resultUnit by remember { mutableStateOf(LengthUnit.MM) }
    var fractionDenom by remember { mutableIntStateOf(16) }
    var operator by remember { mutableStateOf("+") }
    var valueText by remember { mutableStateOf("1500") }
    var feetText by remember { mutableStateOf("4") }
    var inchesText by remember { mutableStateOf("11.25") }
    var noteText by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<MeasurementEntryEntity?>(null) }

    val totalMm = remember(entries) { calculateRunningTotalMm(entries) }

    Column(modifier = modifier.fillMaxSize().background(VoidNavy)) {
        Surface(color = DeepNavy, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("meas_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = IceWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
                    Text(strings.measTitle, style = MaterialTheme.typography.titleLarge, color = IceWhite)
                }
                if (entries.isNotEmpty()) {
                    IconButton(onClick = onClearAll, modifier = Modifier.testTag("meas_clear_btn")) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = strings.clearAll, tint = AlertRose)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Running Total Display Card
            item {
                GlassCard(accentBorder = VerifiedEmerald.copy(alpha = 0.6f), contentPadding = PaddingValues(16.dp)) {
                    Text(strings.measRunningTotal, style = MaterialTheme.typography.labelLarge, color = SilverText)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = UnitMath.formatLengthMm(totalMm, resultUnit, decimals),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = VerifiedEmerald,
                        modifier = Modifier.testTag("meas_total_value")
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "ft-in: ${UnitMath.formatFeetInchesFraction(totalMm, fractionDenom)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = BlueprintCyan
                        )
                        Text(
                            "in: ${UnitMath.formatFractionalInches(totalMm, fractionDenom)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = PrecisionAmber
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // Change Result Unit
                    Text(strings.measResultUnit, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LengthUnit.entries) { u ->
                            FilterChip(
                                selected = resultUnit == u,
                                onClick = { resultUnit = u },
                                label = { Text(u.code, fontFamily = JetBrainsMonoFontFamily) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VerifiedEmerald.copy(alpha = 0.22f),
                                    selectedLabelColor = VerifiedEmerald,
                                    containerColor = DeepNavy,
                                    labelColor = MutedSlate
                                )
                            )
                        }
                    }
                    // Fraction Precision
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.measFractionLabel, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        listOf(2, 4, 8, 16).forEach { denom ->
                            FilterChip(
                                selected = fractionDenom == denom,
                                onClick = { fractionDenom = denom },
                                label = { Text("1/$denom", fontFamily = JetBrainsMonoFontFamily) }
                            )
                        }
                    }
                }
            }

            // Input Controls Card
            item {
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    // Operator selector (+, -, ×, ÷)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("+" to "+", "-" to "−", "*" to "×", "/" to "÷").forEach { (op, sym) ->
                            val selected = operator == op
                            Surface(
                                onClick = { operator = op },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) BlueprintCyan else DeepNavy,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) BlueprintCyan else CardBorderNavy),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("meas_op_$op")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        sym,
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (selected) VoidNavy else IceWhite
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    // Input Unit Selector (shown for + / -)
                    if (operator == "+" || operator == "-") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MeasInputUnit.entries) { u ->
                                FilterChip(
                                    selected = inputUnit == u,
                                    onClick = { inputUnit = u },
                                    label = { Text(u.label, fontFamily = JetBrainsMonoFontFamily) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    if ((operator == "+" || operator == "-") && inputUnit == MeasInputUnit.FT_IN) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            EngineeringInputField(strings.measFeetLabel, feetText, { feetText = it }, "ft", modifier = Modifier.weight(1f))
                            EngineeringInputField(strings.measInchesLabel, inchesText, { inchesText = it }, "in", modifier = Modifier.weight(1f))
                        }
                    } else {
                        EngineeringInputField(
                            label = if (operator == "*" || operator == "/") "Factor" else strings.measValueLabel,
                            value = valueText,
                            onValueChange = { valueText = it },
                            unitSuffix = if (operator == "*" || operator == "/") "×" else inputUnit.code,
                            testTag = "meas_value_input"
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(strings.measNotePlaceholder, color = SubtleSlate) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BlueprintCyan,
                            unfocusedBorderColor = CardBorderNavy,
                            focusedContainerColor = DeepNavy,
                            unfocusedContainerColor = DeepNavy,
                            focusedTextColor = IceWhite,
                            unfocusedTextColor = IceWhite
                        )
                    )

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (operator == "*" || operator == "/") {
                                val factor = UnitMath.parsePositive(valueText) ?: return@Button
                                onAddEntry(operator, UnitMath.format(factor, 3), factor, noteText.trim())
                                noteText = ""
                            } else if (inputUnit == MeasInputUnit.FT_IN) {
                                val mm = parseFeetInchesToMm(feetText, inchesText) ?: return@Button
                                onAddEntry(operator, "${feetText}' ${inchesText}\"", mm, noteText.trim())
                                noteText = ""
                            } else {
                                val v = UnitMath.parseNonNegative(valueText) ?: return@Button
                                val factor = when (inputUnit) {
                                    MeasInputUnit.MM -> 1.0
                                    MeasInputUnit.CM -> 10.0
                                    MeasInputUnit.M -> 1000.0
                                    MeasInputUnit.IN -> 25.4
                                    MeasInputUnit.FT -> 304.8
                                    MeasInputUnit.FT_IN -> 1.0
                                }
                                onAddEntry(operator, "$valueText ${inputUnit.code}", v * factor, noteText.trim())
                                noteText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("meas_add_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = VoidNavy)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.measAddBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Stack / Entries List
            item {
                Text(strings.measHistoryTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
            }

            if (entries.isEmpty()) {
                item {
                    EmptyStatePanel(Icons.Rounded.Straighten, strings.measTitle, strings.measEmptyHint)
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    GlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BlueprintCyan.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val sym = when (entry.operator) { "*" -> "×"; "/" -> "÷"; "-" -> "−"; else -> "+" }
                                    Text(sym, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = BlueprintCyan)
                                }
                                Column {
                                    Text(entry.rawLabel, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = IceWhite)
                                    val sub = buildString {
                                        if (entry.operator == "+" || entry.operator == "-") {
                                            append("${UnitMath.format(entry.valueMm, 2)} mm")
                                        }
                                        if (entry.note.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(entry.note)
                                        }
                                    }
                                    if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                            }
                            Row {
                                IconButton(onClick = { editingEntry = entry }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = BlueprintCyan, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = AlertRose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingEntry?.let { entry ->
        var editVal by remember(entry.id) { mutableStateOf(UnitMath.format(entry.valueMm, 2)) }
        var editNote by remember(entry.id) { mutableStateOf(entry.note) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            containerColor = SlateNavy,
            title = { Text("Edit Entry", color = IceWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngineeringInputField(
                        label = if (entry.operator == "+" || entry.operator == "-") "Value (mm)" else "Factor",
                        value = editVal,
                        onValueChange = { editVal = it },
                        unitSuffix = if (entry.operator == "+" || entry.operator == "-") "mm" else "×"
                    )
                    OutlinedTextField(
                        value = editNote,
                        onValueChange = { editNote = it },
                        label = { Text(strings.measNotePlaceholder) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = UnitMath.parseDouble(editVal)
                    if (v != null && v >= 0.0) {
                        val label = if (entry.operator == "+" || entry.operator == "-") "${UnitMath.format(v, 2)} mm" else UnitMath.format(v, 3)
                        onUpdateEntry(entry.copy(valueMm = v, rawLabel = label, note = editNote))
                    }
                    editingEntry = null
                }) { Text(strings.saveCalc) }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) { Text(strings.cancel) }
            }
        )
    }
}
