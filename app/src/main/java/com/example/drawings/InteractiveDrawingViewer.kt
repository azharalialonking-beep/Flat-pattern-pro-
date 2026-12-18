package com.example.drawings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppStrings
import com.example.model.DrawingSpec
import com.example.ui.theme.*

@Composable
fun InteractiveDrawingViewer(
    spec: DrawingSpec,
    strings: AppStrings,
    modifier: Modifier = Modifier,
    height: Dp = 280.dp,
    onExportPdf: (() -> Unit)? = null
) {
    var scale by remember(spec::class) { mutableFloatStateOf(1f) }
    var offset by remember(spec::class) { mutableStateOf(Offset.Zero) }
    var showGrid by remember { mutableStateOf(true) }
    var fullscreen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedGlassNavy)
            .border(1.dp, CardBorderNavy, RoundedCornerShape(16.dp))
    ) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (strings.isUrdu) spec.titleUr else spec.titleEn,
                style = MaterialTheme.typography.titleSmall,
                color = IceWhite,
                maxLines = 1,
                modifier = Modifier.weight(1f).padding(start = 6.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showGrid = !showGrid }, modifier = Modifier.testTag("drawing_grid_toggle")) {
                    Icon(
                        imageVector = if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                        contentDescription = strings.showGrid,
                        tint = if (showGrid) BlueprintCyan else MutedSlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = { scale = (scale * 1.25f).coerceAtMost(4f) }, modifier = Modifier.testTag("drawing_zoom_in")) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = strings.zoomIn, tint = IceWhite, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { scale = (scale / 1.25f).coerceAtLeast(0.7f) }, modifier = Modifier.testTag("drawing_zoom_out")) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = strings.zoomOut, tint = IceWhite, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { scale = 1f; offset = Offset.Zero }, modifier = Modifier.testTag("drawing_reset")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = strings.resetView, tint = IceWhite, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { fullscreen = true }, modifier = Modifier.testTag("drawing_fullscreen")) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = strings.fullscreenDrawing, tint = BlueprintCyan, modifier = Modifier.size(20.dp))
                }
            }
        }

        // White CAD Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = 8.dp)
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CadPaperWhite)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(0.6f, 4.5f)
                        scale = nextScale
                        offset += pan
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    nc.save()
                    nc.translate(size.width / 2f + offset.x, size.height / 2f + offset.y)
                    nc.scale(scale, scale)
                    nc.translate(-size.width / 2f, -size.height / 2f)
                    EngineeringDrawingRenderer.draw(nc, size.width, size.height, spec, showGrid = showGrid)
                    nc.restore()
                }
            }
        }
    }

    if (fullscreen) {
        Dialog(
            onDismissRequest = { fullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var fsScale by remember { mutableFloatStateOf(1f) }
            var fsOffset by remember { mutableStateOf(Offset.Zero) }
            Surface(modifier = Modifier.fillMaxSize(), color = VoidNavy) {
                Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.appTitle, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                            Text(if (strings.isUrdu) spec.titleUr else spec.titleEn, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        }
                        if (onExportPdf != null) {
                            FilledTonalButton(onClick = onExportPdf, modifier = Modifier.testTag("fs_export_pdf")) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.exportPdf)
                            }
                        }
                        IconButton(onClick = { fullscreen = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.back, tint = IceWhite)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CadPaperWhite)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    fsScale = (fsScale * zoom).coerceIn(0.6f, 5f)
                                    fsOffset += pan
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawIntoCanvas { canvas ->
                                val nc = canvas.nativeCanvas
                                nc.save()
                                nc.translate(size.width / 2f + fsOffset.x, size.height / 2f + fsOffset.y)
                                nc.scale(fsScale, fsScale)
                                nc.translate(-size.width / 2f, -size.height / 2f)
                                EngineeringDrawingRenderer.draw(nc, size.width, size.height, spec, showGrid = showGrid, scaleText = 1.15f)
                                nc.restore()
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { fsScale = (fsScale / 1.25f).coerceAtLeast(0.6f) }) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = strings.zoomOut, tint = IceWhite)
                        }
                        Text("${(fsScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = BlueprintCyan)
                        IconButton(onClick = { fsScale = (fsScale * 1.25f).coerceAtMost(5f) }) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = strings.zoomIn, tint = IceWhite)
                        }
                        IconButton(onClick = { fsScale = 1f; fsOffset = Offset.Zero }) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetView, tint = IceWhite)
                        }
                    }
                }
            }
        }
    }
}
