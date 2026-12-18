package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculations.ConvCategory
import com.example.calculations.ConversionEngine
import com.example.calculations.UnitMath
import com.example.i18n.AppStrings
import com.example.ui.components.EngineeringInputField
import com.example.ui.components.GlassCard
import com.example.ui.theme.*

@Composable
fun UnitConverterScreen(
    strings: AppStrings,
    decimals: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf(ConvCategory.LENGTH) }
    var fromIdx by remember(category) { mutableIntStateOf(0) }
    var toIdx by remember(category) { mutableIntStateOf(if (category.units.size > 4) 4 else 1) }
    var inputStr by remember { mutableStateOf("1000") }

    val fromUnit = category.units.getOrElse(fromIdx) { category.units.first() }
    val toUnit = category.units.getOrElse(toIdx) { category.units.last() }
    val numericVal = UnitMath.parseDouble(inputStr) ?: 0.0
    val converted = ConversionEngine.convert(numericVal, category, fromUnit, toUnit)

    Column(modifier = modifier.fillMaxSize().background(VoidNavy)) {
        Surface(color = DeepNavy, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("conv_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = IceWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.brandOwner, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                    Text(strings.convTitle, style = MaterialTheme.typography.titleLarge, color = IceWhite)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.convCategory, style = MaterialTheme.typography.labelLarge, color = SilverText)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ConvCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(if (strings.isUrdu) cat.labelUr else cat.labelEn) },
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

            item {
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    EngineeringInputField(
                        label = strings.convValue,
                        value = inputStr,
                        onValueChange = { inputStr = it },
                        unitSuffix = fromUnit.code,
                        testTag = "conv_input_value"
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(strings.convFrom, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(category.units.size) { idx ->
                            val u = category.units[idx]
                            FilterChip(
                                selected = fromIdx == idx,
                                onClick = { fromIdx = idx },
                                label = { Text(u.code, fontFamily = JetBrainsMonoFontFamily) }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        IconButton(onClick = { val tmp = fromIdx; fromIdx = toIdx; toIdx = tmp }) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "Swap", tint = BlueprintCyan)
                        }
                    }
                    Text(strings.convTo, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(category.units.size) { idx ->
                            val u = category.units[idx]
                            FilterChip(
                                selected = toIdx == idx,
                                onClick = { toIdx = idx },
                                label = { Text(u.code, fontFamily = JetBrainsMonoFontFamily) }
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(accentBorder = BlueprintCyan.copy(alpha = 0.6f), contentPadding = PaddingValues(18.dp)) {
                    Text("${UnitMath.formatSmart(numericVal, decimals)} ${fromUnit.code} =", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = UnitMath.formatSmart(converted, decimals.coerceAtLeast(3)),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = BlueprintCyan
                        )
                        Text(toUnit.code, style = MaterialTheme.typography.titleLarge, color = IceWhite, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
            }

            item {
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(strings.convAllUnits, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Spacer(Modifier.height(8.dp))
                    category.units.forEachIndexed { idx, target ->
                        val v = ConversionEngine.convert(numericVal, category, fromUnit, target)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${target.name} (${target.code})", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                            Text(
                                UnitMath.formatSmart(v, decimals.coerceAtLeast(3)),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold),
                                color = if (idx == toIdx) BlueprintCyan else IceWhite
                            )
                        }
                        if (idx < category.units.lastIndex) HorizontalDivider(color = CardBorderNavy.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}
