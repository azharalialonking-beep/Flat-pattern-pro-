package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.CalculatorId
import com.example.ui.theme.*

data class CalcVisual(val icon: ImageVector, val accent: Color)

fun visualForCalculator(id: CalculatorId): CalcVisual = when (id) {
    CalculatorId.PIPE -> CalcVisual(Icons.Rounded.Plumbing, Color(0xFF38BDF8))
    CalculatorId.CONE -> CalcVisual(Icons.Rounded.ChangeHistory, Color(0xFF22D3EE))
    CalculatorId.FRUSTUM -> CalcVisual(Icons.Rounded.FilterAlt, Color(0xFF60A5FA))
    CalculatorId.ELBOW -> CalcVisual(Icons.Rounded.TurnRight, Color(0xFFF59E0B))
    CalculatorId.TEE -> CalcVisual(Icons.Rounded.CallSplit, Color(0xFFA78BFA))
    CalculatorId.TANK -> CalcVisual(Icons.Rounded.WaterDrop, Color(0xFF0EA5E9))
    CalculatorId.SHEET_METAL -> CalcVisual(Icons.Rounded.Layers, Color(0xFF34D399))
    CalculatorId.WEIGHT -> CalcVisual(Icons.Rounded.Scale, Color(0xFFFB923C))
    CalculatorId.VOLUME -> CalcVisual(Icons.Rounded.ViewInAr, Color(0xFF38BDF8))
    CalculatorId.SURFACE_AREA -> CalcVisual(Icons.Rounded.SquareFoot, Color(0xFF2DD4BF))
    CalculatorId.HEAT_EXCHANGER -> CalcVisual(Icons.Rounded.DeviceThermostat, Color(0xFFF43F5E))
    CalculatorId.FLANGE -> CalcVisual(Icons.Rounded.Adjust, Color(0xFF818CF8))
    CalculatorId.NOZZLE -> CalcVisual(Icons.Rounded.DonutSmall, Color(0xFF22D3EE))
    CalculatorId.COIL -> CalcVisual(Icons.Rounded.Cyclone, Color(0xFFFBBF24))
    CalculatorId.MEASUREMENT -> CalcVisual(Icons.Rounded.Straighten, Color(0xFF10B981))
    CalculatorId.UNIT_CONVERSION -> CalcVisual(Icons.Rounded.SwapHoriz, Color(0xFF60A5FA))
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Color = CardBorderNavy,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = Brush.verticalGradient(
        listOf(ElevatedGlassNavy.copy(alpha = 0.94f), SlateNavy.copy(alpha = 0.92f))
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, accentBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun CalculatorCategoryCard(
    id: CalculatorId,
    strings: AppStrings,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = visualForCalculator(id)
    val text = strings.calcText(id)
    val starScale by animateFloatAsState(if (isFavorite) 1.15f else 1f, label = "star")

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("calc_card_${id.id}"),
        accentBorder = if (isFavorite) visual.accent.copy(alpha = 0.55f) else CardBorderNavy,
        contentPadding = PaddingValues(12.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(visual.accent.copy(alpha = 0.16f))
                    .border(1.dp, visual.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = text.title,
                    tint = visual.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_btn_${id.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (isFavorite) strings.favoriteRemove else strings.favoriteAdd,
                    tint = if (isFavorite) PrecisionAmber else SubtleSlate,
                    modifier = Modifier.size(20.dp).scale(starScale)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = text.title,
            style = MaterialTheme.typography.titleMedium,
            color = IceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = text.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MutedSlate,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EngineeringInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unitSuffix: String,
    isInteger: Boolean = false,
    optionalTag: String? = null,
    modifier: Modifier = Modifier,
    testTag: String = "input_field"
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = SilverText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (optionalTag != null) {
                Text(text = optionalTag, style = MaterialTheme.typography.labelSmall, color = SubtleSlate)
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = { raw ->
                val filtered = if (isInteger) raw.filter { it.isDigit() }
                else raw.filter { it.isDigit() || it == '.' || it == '-' }
                onValueChange(filtered)
            },
            modifier = Modifier.fillMaxWidth().testTag(testTag),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = IceWhite
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isInteger) KeyboardType.Number else KeyboardType.Decimal
            ),
            trailingIcon = if (unitSuffix.isNotEmpty()) {
                {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BlueprintCyan.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(unitSuffix, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                    }
                }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BlueprintCyan,
                unfocusedBorderColor = CardBorderNavy,
                focusedContainerColor = DeepNavy,
                unfocusedContainerColor = DeepNavy,
                cursorColor = BlueprintCyan
            ),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
fun StatusPill(text: String, color: Color, icon: ImageVector? = null) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        }
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BlueprintCyan.copy(alpha = 0.12f))
                    .border(1.dp, BlueprintCyan.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = BlueprintCyan, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
        }
    }
}
