package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.CalculatorId
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    strings: AppStrings,
    searchQuery: String,
    favoriteIds: Set<String>,
    recentIds: List<CalculatorId>,
    onSearchChange: (String) -> Unit,
    onOpenCalculator: (CalculatorId) -> Unit,
    onToggleFavorite: (CalculatorId) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allIds = remember { CalculatorId.entries }
    val filteredIds = remember(searchQuery, strings.lang) {
        if (searchQuery.isBlank()) allIds
        else {
            val q = searchQuery.trim().lowercase()
            allIds.filter { id ->
                val txt = strings.calcText(id)
                txt.title.lowercase().contains(q) ||
                    txt.subtitle.lowercase().contains(q) ||
                    id.id.replace("_", " ").contains(q) ||
                    id.group.labelEn.lowercase().contains(q)
            }
        }
    }
    val favoriteCalcs = remember(favoriteIds) { allIds.filter { favoriteIds.contains(it.id) } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidNavy),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Branding Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, CardBorderNavy, RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = strings.appTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    VoidNavy.copy(alpha = 0.94f),
                                    DeepNavy.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(strings.brandOwner, BlueprintCyan, Icons.Rounded.Verified)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = onToggleLanguage,
                                shape = CircleShape,
                                color = ElevatedGlassNavy.copy(alpha = 0.85f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderNavy),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_lang_toggle")
                            ) {
                                Text(
                                    text = if (strings.lang == AppLanguage.ENGLISH) "اردو" else "EN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BlueprintCyan,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("hero_settings_btn")) {
                                Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle, tint = IceWhite)
                            }
                        }
                    }

                    Column {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = IceWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverText,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(strings.modulesCountLabel, SteelBlue)
                            StatusPill(strings.offlineBadge, VerifiedEmerald, Icons.Rounded.OfflinePin)
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_search"),
                placeholder = {
                    Text(strings.searchPlaceholder, color = SubtleSlate)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = BlueprintCyan)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.clearAll, tint = MutedSlate)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BlueprintCyan,
                    unfocusedBorderColor = CardBorderNavy,
                    focusedContainerColor = SlateNavy,
                    unfocusedContainerColor = SlateNavy,
                    focusedTextColor = IceWhite,
                    unfocusedTextColor = IceWhite
                )
            )
        }

        // Quick Tools Highlight Row (Measurement & Unit Converter)
        if (searchQuery.isBlank()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionBanner(
                        icon = Icons.Rounded.Straighten,
                        accent = VerifiedEmerald,
                        title = strings.calcText(CalculatorId.MEASUREMENT).shortName,
                        subtitle = "mm • ft-in • 1/16\"",
                        onClick = { onOpenCalculator(CalculatorId.MEASUREMENT) },
                        modifier = Modifier.weight(1f).testTag("quick_measure_btn")
                    )
                    QuickActionBanner(
                        icon = Icons.Rounded.SwapHoriz,
                        accent = BlueprintCyan,
                        title = strings.calcText(CalculatorId.UNIT_CONVERSION).shortName,
                        subtitle = "9 unit groups",
                        onClick = { onOpenCalculator(CalculatorId.UNIT_CONVERSION) },
                        modifier = Modifier.weight(1f).testTag("quick_convert_btn")
                    )
                }
            }
        }

        // Favorites Horizontal Strip
        if (favoriteCalcs.isNotEmpty() && searchQuery.isBlank()) {
            item {
                SectionHeader(strings.favoritesTitle, Icons.Rounded.Star, PrecisionAmber)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favoriteCalcs, key = { "fav_${it.id}" }) { id ->
                        MiniCalcChip(id, strings) { onOpenCalculator(id) }
                    }
                }
            }
        }

        // Recently Used Horizontal Strip
        if (recentIds.isNotEmpty() && searchQuery.isBlank()) {
            item {
                SectionHeader(strings.recentlyUsedTitle, Icons.Rounded.History, BlueprintCyan)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentIds, key = { "rec_${it.id}" }) { id ->
                        MiniCalcChip(id, strings) { onOpenCalculator(id) }
                    }
                }
            }
        }

        // All 16 Engineering Modules Grid (2 columns per row)
        item {
            SectionHeader(strings.allCategoriesTitle, Icons.Rounded.GridView, SteelBlue)
        }

        if (filteredIds.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Rounded.SearchOff, strings.emptySearchTitle, strings.emptySearchBody)
            }
        } else {
            val rows = filteredIds.chunked(2)
            items(rows.size) { rowIndex ->
                val pair = rows[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${strings.brandOwner} • ${strings.appTitle} • ${strings.offlineModulesLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = SubtleSlate,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = IceWhite)
    }
}

@Composable
private fun QuickActionBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        accentBorder = accent.copy(alpha = 0.45f),
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSlate, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MiniCalcChip(id: CalculatorId, strings: AppStrings, onClick: () -> Unit) {
    val visual = visualForCalculator(id)
    val text = strings.calcText(id)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = ElevatedGlassNavy,
        border = androidx.compose.foundation.BorderStroke(1.dp, visual.accent.copy(alpha = 0.4f)),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(visual.icon, contentDescription = null, tint = visual.accent, modifier = Modifier.size(18.dp))
            Text(text.shortName, style = MaterialTheme.typography.labelLarge, color = IceWhite)
        }
    }
}
