package com.example.drawings

import android.graphics.*
import com.example.calculations.UnitMath
import com.example.model.DrawingSpec
import com.example.model.LengthUnit
import kotlin.math.*

/**
 * Unified 2D CAD technical drawing renderer writing directly to [android.graphics.Canvas].
 * Shared by both the live interactive Compose Canvas viewer and the offline PDF generator
 * to guarantee 100% parity (white background, black engineering lines, blue dimensions, red centerlines).
 */
object EngineeringDrawingRenderer {

    private val bgPaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1.5f
    }
    private val gridMinorPaint = Paint().apply {
        color = Color.parseColor("#EEF3F8"); style = Paint.Style.STROKE; strokeWidth = 0.8f
    }
    private val gridMajorPaint = Paint().apply {
        color = Color.parseColor("#D5E2F0"); style = Paint.Style.STROKE; strokeWidth = 1.1f
    }
    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A"); style = Paint.Style.STROKE; strokeWidth = 2.4f
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val thinInkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155"); style = Paint.Style.STROKE; strokeWidth = 1.2f
    }
    private val fillSteelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(26, 2, 132, 199); style = Paint.Style.FILL
    }
    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0369A1"); style = Paint.Style.STROKE; strokeWidth = 1.4f
    }
    private val dimTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0369A1"); textSize = 18f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A"); textSize = 16f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DC2626"); style = Paint.Style.STROKE; strokeWidth = 1.2f
        pathEffect = DashPathEffect(floatArrayOf(12f, 6f, 3f, 6f), 0f)
    }
    private val cutDashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D97706"); style = Paint.Style.STROKE; strokeWidth = 1.6f
        pathEffect = DashPathEffect(floatArrayOf(8f, 5f), 0f)
    }
    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(225, 255, 255, 255); style = Paint.Style.FILL
    }

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        spec: DrawingSpec,
        showGrid: Boolean = true,
        scaleText: Float = 1f
    ) {
        if (width <= 10f || height <= 10f) return
        val s = (min(width, height) / 420f).coerceIn(0.65f, 1.8f) * scaleText
        dimTextPaint.textSize = 13.5f * s
        titlePaint.textSize = 12f * s
        inkPaint.strokeWidth = 2.0f * s
        thinInkPaint.strokeWidth = 1.0f * s
        dimPaint.strokeWidth = 1.2f * s
        centerPaint.strokeWidth = 1.0f * s

        canvas.drawRect(0f, 0f, width, height, bgPaint)
        if (showGrid) {
            val minor = 20f * s
            var x = 0f
            var i = 0
            while (x <= width) {
                canvas.drawLine(x, 0f, x, height, if (i % 4 == 0) gridMajorPaint else gridMinorPaint)
                x += minor; i++
            }
            var y = 0f
            var j = 0
            while (y <= height) {
                canvas.drawLine(0f, y, width, y, if (j % 4 == 0) gridMajorPaint else gridMinorPaint)
                y += minor; j++
            }
        }
        canvas.drawRect(2f, 2f, width - 2f, height - 2f, borderPaint)

        val pad = 42f * s
        val contentLeft = pad
        val contentTop = pad * 0.9f
        val contentRight = width - pad
        val contentBottom = height - pad * 1.15f
        val cw = (contentRight - contentLeft).coerceAtLeast(40f)
        val ch = (contentBottom - contentTop).coerceAtLeast(40f)
        val cx = contentLeft + cw / 2f
        val cy = contentTop + ch / 2f

        when (spec) {
            is DrawingSpec.ConeFlatPattern -> drawCone(canvas, spec, cx, cy, cw, ch, s)
            is DrawingSpec.PipeLayout -> drawPipe(canvas, spec, contentLeft, contentTop, cw, ch, s)
            is DrawingSpec.ElbowMiter -> drawElbow(canvas, spec, cx, cy, cw, ch, s)
            is DrawingSpec.TeeTemplate -> drawTee(canvas, spec, contentLeft, contentTop, cw, ch, s)
            is DrawingSpec.TankSchematic -> drawTank(canvas, spec, cx, cy, cw, ch, s)
            is DrawingSpec.SheetLayout -> drawSheet(canvas, spec, cx, cy, cw, ch, s)
            is DrawingSpec.ShapeCrossSection -> drawCrossSection(canvas, spec, cx, cy, cw, ch, s)
            is DrawingSpec.HeatExchangerLayout -> drawHeatExchanger(canvas, spec, cx, cy, cw, ch, s)
            is DrawingSpec.FlangeDrawing -> drawFlange(canvas, spec, cx, cy, cw, ch, s)
            is DrawingSpec.NozzleTemplate -> drawNozzle(canvas, spec, contentLeft, contentTop, cw, ch, s)
            is DrawingSpec.SpiralCoilDrawing -> drawCoil(canvas, spec, cx, cy, cw, ch, s)
        }

        // Title block bottom-right / bottom-left CAD strip
        val stripY = height - 10f * s
        titlePaint.textAlign = Paint.Align.LEFT
        titlePaint.color = Color.parseColor("#0F172A")
        canvas.drawText(spec.titleEn.uppercase(), 12f * s, stripY, titlePaint)
        titlePaint.textAlign = Paint.Align.RIGHT
        titlePaint.color = Color.parseColor("#0369A1")
        canvas.drawText(spec.subtitle, width - 12f * s, stripY, titlePaint)
    }

    private fun drawCone(c: Canvas, spec: DrawingSpec.ConeFlatPattern, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        val angleDeg = spec.sectorAngleDeg.coerceIn(10.0, 355.0)
        val halfRad = UnitMath.degToRad(angleDeg / 2.0)
        val rOut = spec.outerRadiusMm.coerceAtLeast(1.0)
        val rRatio = (spec.innerRadiusMm / rOut).coerceIn(0.0, 0.96)

        // Compute bounding box of the sector pointing UP (centered at -90°)
        val startDeg = -90f - (angleDeg / 2.0).toFloat()
        val sweepDeg = angleDeg.toFloat()
        val unitPts = mutableListOf(PointF(0f, 0f))
        val steps = 36
        for (i in 0..steps) {
            val a = UnitMath.degToRad(-90.0 - angleDeg / 2.0 + angleDeg * i / steps)
            unitPts.add(PointF(cos(a).toFloat(), sin(a).toFloat()))
            if (rRatio > 0.01) unitPts.add(PointF((rRatio * cos(a)).toFloat(), (rRatio * sin(a)).toFloat()))
        }
        val minX = unitPts.minOf { it.x }
        val maxX = unitPts.maxOf { it.x }
        val minY = unitPts.minOf { it.y }
        val maxY = unitPts.maxOf { it.y }
        val spanX = (maxX - minX).coerceAtLeast(0.1f)
        val spanY = (maxY - minY).coerceAtLeast(0.1f)
        val pxPerUnit = min(cw * 0.88f / spanX, ch * 0.84f / spanY)

        val ox = cx - ((minX + maxX) / 2f) * pxPerUnit
        val oy = cy - ((minY + maxY) / 2f) * pxPerUnit
        val drawROut = pxPerUnit
        val drawRIn = (rRatio * pxPerUnit).toFloat()

        val outerRect = RectF(ox - drawROut, oy - drawROut, ox + drawROut, oy + drawROut)
        val innerRect = RectF(ox - drawRIn, oy - drawRIn, ox + drawRIn, oy + drawRIn)

        val path = Path().apply {
            arcTo(outerRect, startDeg, sweepDeg, true)
            if (drawRIn > 1f) {
                arcTo(innerRect, startDeg + sweepDeg, -sweepDeg, false)
            } else {
                lineTo(ox, oy)
            }
            close()
        }
        c.drawPath(path, fillSteelPaint)
        c.drawPath(path, inkPaint)

        // Division rays
        val divs = spec.divisions.coerceIn(4, 24)
        for (i in 1 until divs) {
            val a = UnitMath.degToRad(-90.0 - angleDeg / 2.0 + angleDeg * i / divs)
            c.drawLine(
                ox + drawRIn * cos(a).toFloat(), oy + drawRIn * sin(a).toFloat(),
                ox + drawROut * cos(a).toFloat(), oy + drawROut * sin(a).toFloat(),
                thinInkPaint
            )
        }
        // Centerline
        c.drawLine(ox, oy, ox, oy - drawROut - 12f * s, centerPaint)

        // Apex dot
        c.drawCircle(ox, oy, 3.5f * s, dimPaint)

        // Radius & angle labels
        val rightEdgeX = ox + drawROut * cos(-Math.PI / 2 + halfRad).toFloat()
        val rightEdgeY = oy + drawROut * sin(-Math.PI / 2 + halfRad).toFloat()
        drawLabelChip(c, "R1=${fmtU(spec.outerRadiusMm, spec.unit)}", (ox + rightEdgeX) / 2f + 16f * s, (oy + rightEdgeY) / 2f, s)
        if (spec.innerRadiusMm > 1.0) {
            val rInX = ox + drawRIn * cos(-Math.PI / 2 - halfRad).toFloat()
            val rInY = oy + drawRIn * sin(-Math.PI / 2 - halfRad).toFloat()
            drawLabelChip(c, "R2=${fmtU(spec.innerRadiusMm, spec.unit)}", (ox + rInX) / 2f - 18f * s, (oy + rInY) / 2f, s)
        }
        drawLabelChip(c, "θ=${UnitMath.format(spec.sectorAngleDeg, 1)}°", ox, oy - drawROut - 16f * s, s)
        drawDimLine(c, ox - drawROut * sin(halfRad).toFloat(), oy - drawROut * cos(halfRad).toFloat(), ox + drawROut * sin(halfRad).toFloat(), oy - drawROut * cos(halfRad).toFloat(), "Ø${fmtU(spec.largeDiaMm, spec.unit)}", 14f * s, s)
    }

    private fun drawPipe(c: Canvas, spec: DrawingSpec.PipeLayout, left: Float, top: Float, cw: Float, ch: Float, s: Float) {
        val hasCurve = spec.cutCurve.any { abs(it.y) > 0.01 }
        if (!hasCurve) {
            // Side elevation + cross section
            val pipeW = cw * 0.54f
            val pipeH = (ch * 0.42f).coerceAtMost(pipeW * 0.7f)
            val px = left + cw * 0.06f
            val py = top + (ch - pipeH) / 2f
            c.drawRect(px, py, px + pipeW, py + pipeH, fillSteelPaint)
            c.drawRect(px, py, px + pipeW, py + pipeH, inkPaint)
            c.drawLine(px - 12f * s, py + pipeH / 2f, px + pipeW + 12f * s, py + pipeH / 2f, centerPaint)
            drawDimLine(c, px, py + pipeH, px + pipeW, py + pipeH, "L=${fmtU(spec.lengthMm, spec.unit)}", 24f * s, s)
            drawDimLine(c, px, py, px, py + pipeH, "Ø${fmtU(spec.odMm, spec.unit)}", -28f * s, s, vertical = true)

            // Cross section circle
            val rad = min(cw * 0.14f, pipeH * 0.5f)
            val ccx = left + cw * 0.82f
            val ccy = py + pipeH / 2f
            val innerRad = (rad * (spec.idMm / spec.odMm)).toFloat()
            c.drawCircle(ccx, ccy, rad, fillSteelPaint)
            c.drawCircle(ccx, ccy, rad, inkPaint)
            c.drawCircle(ccx, ccy, innerRad, bgPaint)
            c.drawCircle(ccx, ccy, innerRad, inkPaint)
            c.drawLine(ccx - rad - 10f * s, ccy, ccx + rad + 10f * s, ccy, centerPaint)
            c.drawLine(ccx, ccy - rad - 10f * s, ccx, ccy + rad + 10f * s, centerPaint)
            drawLabelChip(c, "ID=${fmtU(spec.idMm, spec.unit)}", ccx, ccy + rad + 18f * s, s)
        } else {
            // Flat 2D cutting template curve
            val maxX = spec.cutCurve.maxOf { it.x }.coerceAtLeast(1.0)
            val maxY = spec.cutCurve.maxOf { it.y }.coerceAtLeast(1.0)
            val plotW = cw * 0.88f
            val plotH = ch * 0.68f
            val sx = left + (cw - plotW) / 2f
            val baseY = top + ch * 0.82f
            val path = Path().apply {
                moveTo(sx, baseY)
                spec.cutCurve.forEach { p ->
                    lineTo(sx + (p.x / maxX).toFloat() * plotW, baseY - (p.y / maxY).toFloat() * plotH)
                }
                lineTo(sx + plotW, baseY)
                close()
            }
            c.drawPath(path, fillSteelPaint)
            c.drawPath(path, inkPaint)
            // Vertical ordinate lines
            spec.cutCurve.forEachIndexed { idx, p ->
                if (idx % 1 == 0) {
                    val x = sx + (p.x / maxX).toFloat() * plotW
                    val y = baseY - (p.y / maxY).toFloat() * plotH
                    c.drawLine(x, baseY, x, y, thinInkPaint)
                }
            }
            drawDimLine(c, sx, baseY, sx + plotW, baseY, "C=${fmtU(maxX, spec.unit)}", 22f * s, s)
            drawLabelChip(c, "MAX Y=${fmtU(maxY, spec.unit)}", sx + plotW / 2f, baseY - plotH - 14f * s, s)
        }
    }

    private fun drawElbow(c: Canvas, spec: DrawingSpec.ElbowMiter, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        if (spec.isSheetBend) {
            val len = min(cw, ch) * 0.36f
            val bendRad = UnitMath.degToRad(spec.totalAngleDeg.coerceIn(10.0, 170.0))
            val startX = cx - len * 0.8f
            val startY = cy + len * 0.45f
            val cornerX = startX + len * 0.9f
            val cornerY = startY
            val endX = cornerX + len * 0.9f * cos(-Math.PI + bendRad).toFloat()
            val endY = cornerY + len * 0.9f * sin(-Math.PI + bendRad).toFloat()

            inkPaint.strokeWidth = 5f * s
            c.drawLine(startX, startY, cornerX, cornerY, inkPaint)
            c.drawLine(cornerX, cornerY, endX, endY, inkPaint)
            inkPaint.strokeWidth = 2f * s
            c.drawCircle(cornerX, cornerY, 5f * s, dimPaint)
            drawLabelChip(c, "θ=${UnitMath.format(spec.totalAngleDeg, 1)}°", cornerX + 26f * s, cornerY - 18f * s, s)
            drawLabelChip(c, "BA=${fmtU(spec.bendAllowanceMm, spec.unit)}", cx, startY - len * 0.55f, s)
            drawDimLine(c, startX, startY + 26f * s, endX, endY + 26f * s, "FLAT=${fmtU(spec.bendLengthMm, spec.unit)}", 16f * s, s)
            return
        }

        val totalDeg = spec.totalAngleDeg.coerceIn(10.0, 180.0)
        val segs = spec.segments.coerceIn(2, 12)
        val rOutRatio = 1.0 + (spec.odMm / (2.0 * spec.clrMm)).coerceIn(0.05, 0.85)
        val rInRatio = 1.0 - (spec.odMm / (2.0 * spec.clrMm)).coerceIn(0.05, 0.85)
        val scaleR = min(cw, ch) * 0.72f / (rOutRatio.toFloat() * 1.6f)
        val ox = cx - scaleR * 0.42f
        val oy = cy + scaleR * 0.45f
        val rMid = scaleR
        val rIn = (scaleR * rInRatio).toFloat()
        val rOut = (scaleR * rOutRatio).toFloat()

        // Draw segmented miter polygons
        val stepDeg = totalDeg / (segs - 1).coerceAtLeast(1)
        val miterPts = (0 until segs).map { i ->
            val a = if (i == 0) 0.0 else if (i == segs - 1) totalDeg else (i - 0.5) * stepDeg
            UnitMath.degToRad(a)
        }
        val miterAngles = buildList {
            add(0.0)
            for (i in 0 until segs - 1) add(UnitMath.degToRad((i + 0.5) * stepDeg))
            add(UnitMath.degToRad(totalDeg))
        }
        for (i in 0 until miterAngles.size - 1) {
            val a0 = miterAngles[i]
            val a1 = miterAngles[i + 1]
            val path = Path().apply {
                moveTo(ox + rIn * cos(a0).toFloat(), oy - rIn * sin(a0).toFloat())
                lineTo(ox + rOut * cos(a0).toFloat(), oy - rOut * sin(a0).toFloat())
                lineTo(ox + rOut * cos(a1).toFloat(), oy - rOut * sin(a1).toFloat())
                lineTo(ox + rIn * cos(a1).toFloat(), oy - rIn * sin(a1).toFloat())
                close()
            }
            c.drawPath(path, fillSteelPaint)
            c.drawPath(path, inkPaint)
        }
        // Centerline arc
        val midRect = RectF(ox - rMid, oy - rMid, ox + rMid, oy + rMid)
        c.drawArc(midRect, 0f, -totalDeg.toFloat(), false, centerPaint)
        // Origin mark
        c.drawCircle(ox, oy, 3f * s, dimPaint)
        c.drawLine(ox, oy, ox + rOut * cos(UnitMath.degToRad(totalDeg / 2.0)).toFloat(), oy - rOut * sin(UnitMath.degToRad(totalDeg / 2.0)).toFloat(), dimPaint)
        drawLabelChip(c, "CLR=${fmtU(spec.clrMm, spec.unit)}", ox + rMid * 0.45f, oy - rMid * 0.25f, s)
        drawLabelChip(c, "β=${UnitMath.format(spec.cutAngleDeg, 1)}°", cx, cy - ch * 0.36f, s)
        drawLabelChip(c, "${segs} segs | Ø${fmtU(spec.odMm, spec.unit)}", ox + rMid * 0.6f, oy + 20f * s, s)
        val _ignored = miterPts
    }

    private fun drawTee(c: Canvas, spec: DrawingSpec.TeeTemplate, left: Float, top: Float, cw: Float, ch: Float, s: Float) {
        val maxX = spec.coordinates.maxOfOrNull { it.x }?.coerceAtLeast(1.0) ?: 1.0
        val maxY = spec.coordinates.maxOfOrNull { it.y }?.coerceAtLeast(1.0) ?: 1.0
        val tplW = cw * 0.58f
        val tplH = ch * 0.58f
        val sx = left + 8f * s
        val baseY = top + ch * 0.80f

        val path = Path().apply {
            moveTo(sx, baseY)
            spec.coordinates.forEach { p ->
                lineTo(sx + (p.x / maxX).toFloat() * tplW, baseY - (p.y / maxY).toFloat() * tplH)
            }
            lineTo(sx + tplW, baseY)
            close()
        }
        c.drawPath(path, fillSteelPaint)
        c.drawPath(path, inkPaint)
        spec.coordinates.forEachIndexed { idx, p ->
            if (idx % 2 == 0) {
                val px = sx + (p.x / maxX).toFloat() * tplW
                val py = baseY - (p.y / maxY).toFloat() * tplH
                c.drawLine(px, baseY, px, py, thinInkPaint)
            }
        }
        drawDimLine(c, sx, baseY, sx + tplW, baseY, "C=${fmtU(maxX, spec.unit)}", 22f * s, s)
        drawLabelChip(c, "H=${fmtU(maxY, spec.unit)}", sx + tplW / 2f, baseY - tplH - 14f * s, s)

        // Header opening ellipse on the right
        val ecx = left + cw * 0.82f
        val ecy = top + ch * 0.52f
        val rx = cw * 0.12f
        val ry = (rx * (spec.holeMajorMm / spec.holeMinorMm.coerceAtLeast(1.0)).toFloat()).coerceIn(rx * 0.7f, ch * 0.3f)
        c.drawOval(RectF(ecx - rx, ecy - ry, ecx + rx, ecy + ry), fillSteelPaint)
        c.drawOval(RectF(ecx - rx, ecy - ry, ecx + rx, ecy + ry), cutDashPaint)
        c.drawLine(ecx - rx - 8f * s, ecy, ecx + rx + 8f * s, ecy, centerPaint)
        c.drawLine(ecx, ecy - ry - 8f * s, ecx, ecy + ry + 8f * s, centerPaint)
        drawLabelChip(c, "OPENING", ecx, ecy - ry - 14f * s, s)
        drawLabelChip(c, "${fmtU(spec.holeMinorMm, spec.unit)}", ecx, ecy + ry + 16f * s, s)
    }

    private fun drawTank(c: Canvas, spec: DrawingSpec.TankSchematic, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        val w = cw * 0.56f
        val h = ch * 0.58f
        val left = cx - w / 2f
        val top = cy - h / 2f
        val right = cx + w / 2f
        val bottom = cy + h / 2f

        when (spec.tankType) {
            "conical" -> {
                val p = Path().apply { moveTo(left, top); lineTo(right, top); lineTo(cx, bottom); close() }
                c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
            }
            "conical_bottom" -> {
                val bodyBottom = top + h * 0.68f
                val p = Path().apply { moveTo(left, top); lineTo(right, top); lineTo(right, bodyBottom); lineTo(cx, bottom); lineTo(left, bodyBottom); close() }
                c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
                c.drawLine(left, bodyBottom, right, bodyBottom, thinInkPaint)
            }
            "rect_hopper", "circ_hopper", "frustum" -> {
                val botW = w * 0.36f
                val p = Path().apply { moveTo(left, top); lineTo(right, top); lineTo(cx + botW / 2f, bottom); lineTo(cx - botW / 2f, bottom); close() }
                c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
            }
            "cyl_horiz" -> {
                val hh = h * 0.62f
                val hw = cw * 0.72f
                val rl = cx - hw / 2f; val rt = cy - hh / 2f
                val rr = RectF(rl, rt, rl + hw, rt + hh)
                c.drawRoundRect(rr, hh * 0.35f, hh * 0.5f, fillSteelPaint)
                c.drawRoundRect(rr, hh * 0.35f, hh * 0.5f, inkPaint)
                c.drawLine(rl - 10f * s, cy, rl + hw + 10f * s, cy, centerPaint)
                drawDimLine(c, rl, rt + hh, rl + hw, rt + hh, "L=${fmtU(spec.heightMm, spec.unit)}", 24f * s, s)
                drawDimLine(c, rl, rt, rl, rt + hh, "Ø${fmtU(spec.dimAMm, spec.unit)}", -24f * s, s, vertical = true)
                return
            }
            else -> {
                c.drawRect(left, top, right, bottom, fillSteelPaint)
                c.drawRect(left, top, right, bottom, inkPaint)
                if (spec.tankType == "cyl_vert") {
                    c.drawOval(RectF(left, top - 12f * s, right, top + 12f * s), fillSteelPaint)
                    c.drawOval(RectF(left, top - 12f * s, right, top + 12f * s), inkPaint)
                }
            }
        }
        c.drawLine(cx, top - 14f * s, cx, bottom + 14f * s, centerPaint)
        drawDimLine(c, left, top, right, top, "A=${fmtU(spec.dimAMm, spec.unit)}", -18f * s, s)
        drawDimLine(c, right, top, right, bottom, "H=${fmtU(spec.heightMm, spec.unit)}", 28f * s, s, vertical = true)
        drawLabelChip(c, "${UnitMath.format(spec.capacityLitres, 0)} L", cx, cy, s)
    }

    private fun drawSheet(c: Canvas, spec: DrawingSpec.SheetLayout, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        val ratio = (spec.sheetLenMm / spec.sheetWidMm.coerceAtLeast(1.0)).toFloat().coerceIn(0.4f, 3.0f)
        val drawW = if (cw / ch > ratio) ch * 0.72f * ratio else cw * 0.84f
        val drawH = drawW / ratio
        val l = cx - drawW / 2f; val t = cy - drawH / 2f
        c.drawRect(l, t, l + drawW, t + drawH, bgPaint)
        c.drawRect(l, t, l + drawW, t + drawH, inkPaint)

        val cols = floor(spec.sheetLenMm / spec.partLenMm.coerceAtLeast(1.0)).toInt().coerceAtLeast(1)
        val rows = floor(spec.sheetWidMm / spec.partWidMm.coerceAtLeast(1.0)).toInt().coerceAtLeast(1)
        val pw = (spec.partLenMm / spec.sheetLenMm.coerceAtLeast(1.0)).toFloat() * drawW
        val ph = (spec.partWidMm / spec.sheetWidMm.coerceAtLeast(1.0)).toFloat() * drawH
        for (r in 0 until rows.coerceAtMost(12)) {
            for (col in 0 until cols.coerceAtMost(12)) {
                val x = l + col * pw
                val y = t + r * ph
                c.drawRect(x + 1.5f, y + 1.5f, x + pw - 1.5f, y + ph - 1.5f, fillSteelPaint)
                c.drawRect(x + 1.5f, y + 1.5f, x + pw - 1.5f, y + ph - 1.5f, dimPaint)
            }
        }
        drawDimLine(c, l, t + drawH, l + drawW, t + drawH, "SHEET L=${fmtU(spec.sheetLenMm, spec.unit)}", 22f * s, s)
        drawDimLine(c, l, t, l, t + drawH, "W=${fmtU(spec.sheetWidMm, spec.unit)}", -24f * s, s, vertical = true)
        drawLabelChip(c, "${spec.countPerSheet} PCS | ${UnitMath.format(spec.utilizationPct, 1)}%", cx, t - 14f * s, s)
    }

    private fun drawCrossSection(c: Canvas, spec: DrawingSpec.ShapeCrossSection, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        val sz = min(cw, ch) * 0.56f
        val l = cx - sz / 2f; val t = cy - sz / 2f
        val thick = (sz * 0.14f).coerceIn(8f * s, 26f * s)
        when (spec.shapeCode) {
            "round_pipe" -> {
                c.drawCircle(cx, cy, sz / 2f, fillSteelPaint); c.drawCircle(cx, cy, sz / 2f, inkPaint)
                c.drawCircle(cx, cy, sz / 2f - thick, bgPaint); c.drawCircle(cx, cy, sz / 2f - thick, inkPaint)
            }
            "round_bar", "circle", "sphere", "cylinder", "hemisphere" -> {
                c.drawCircle(cx, cy, sz / 2f, fillSteelPaint); c.drawCircle(cx, cy, sz / 2f, inkPaint)
            }
            "square_pipe", "rect_pipe" -> {
                c.drawRect(l, t, l + sz, t + sz * 0.78f, fillSteelPaint); c.drawRect(l, t, l + sz, t + sz * 0.78f, inkPaint)
                c.drawRect(l + thick, t + thick, l + sz - thick, t + sz * 0.78f - thick, bgPaint)
                c.drawRect(l + thick, t + thick, l + sz - thick, t + sz * 0.78f - thick, inkPaint)
            }
            "angle" -> {
                val p = Path().apply { moveTo(l, t); lineTo(l + thick, t); lineTo(l + thick, t + sz - thick); lineTo(l + sz, t + sz - thick); lineTo(l + sz, t + sz); lineTo(l, t + sz); close() }
                c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
            }
            "channel" -> {
                val w = sz * 0.65f; val cl = cx - w / 2f
                val p = Path().apply { moveTo(cl, t); lineTo(cl + w, t); lineTo(cl + w, t + thick); lineTo(cl + thick, t + thick); lineTo(cl + thick, t + sz - thick); lineTo(cl + w, t + sz - thick); lineTo(cl + w, t + sz); lineTo(cl, t + sz); close() }
                c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
            }
            "ibeam" -> {
                val w = sz * 0.68f; val il = cx - w / 2f
                val p = Path().apply {
                    moveTo(il, t); lineTo(il + w, t); lineTo(il + w, t + thick); lineTo(cx + thick / 2, t + thick)
                    lineTo(cx + thick / 2, t + sz - thick); lineTo(il + w, t + sz - thick); lineTo(il + w, t + sz)
                    lineTo(il, t + sz); lineTo(il, t + sz - thick); lineTo(cx - thick / 2, t + sz - thick)
                    lineTo(cx - thick / 2, t + thick); lineTo(il, t + thick); close()
                }
                c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
            }
            "cone", "pyramid" -> {
                val p = Path().apply { moveTo(cx, t); lineTo(l + sz, t + sz); lineTo(l, t + sz); close() }
                c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
            }
            else -> {
                c.drawRect(l, t + sz * 0.14f, l + sz, t + sz * 0.86f, fillSteelPaint)
                c.drawRect(l, t + sz * 0.14f, l + sz, t + sz * 0.86f, inkPaint)
            }
        }
        c.drawLine(cx - sz * 0.65f, cy, cx + sz * 0.65f, cy, centerPaint)
        c.drawLine(cx, cy - sz * 0.65f, cx, cy + sz * 0.65f, centerPaint)
        drawLabelChip(c, spec.labelA, cx, t + sz + 18f * s, s)
        drawLabelChip(c, spec.metricText, cx, t - 14f * s, s)
    }

    private fun drawHeatExchanger(c: Canvas, spec: DrawingSpec.HeatExchangerLayout, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        val shellR = min(cw, ch) * 0.36f
        c.drawCircle(cx, cy, shellR, fillSteelPaint)
        c.drawCircle(cx, cy, shellR, inkPaint)
        c.drawLine(cx - shellR - 14f * s, cy, cx + shellR + 14f * s, cy, centerPaint)
        c.drawLine(cx, cy - shellR - 14f * s, cx, cy + shellR + 14f * s, centerPaint)

        val scale = (2f * shellR) / spec.shellIdMm.coerceAtLeast(1.0).toFloat()
        val pPx = (spec.tubePitchMm * scale).toFloat().coerceAtLeast(10f * s)
        val tRad = (spec.tubeOdMm * 0.5f * scale).toFloat().coerceIn(3f * s, pPx * 0.42f)
        var drawn = 0
        val maxDraw = spec.tubeCount.coerceAtMost(140)
        val rowStep = pPx * 0.866f
        val maxRings = ((shellR * 2f) / rowStep).toInt().coerceAtMost(14)
        outer@ for (ry in -maxRings..maxRings) {
            val y = ry * rowStep
            val xOffset = if (abs(ry) % 2 == 1) pPx / 2f else 0f
            for (rx in -maxRings..maxRings) {
                val x = rx * pPx + xOffset
                if (sqrt(x * x + y * y) + tRad < shellR * 0.92f) {
                    c.drawCircle(cx + x, cy + y, tRad, bgPaint)
                    c.drawCircle(cx + x, cy + y, tRad, dimPaint)
                    drawn++
                    if (drawn >= maxDraw) break@outer
                }
            }
        }
        drawLabelChip(c, "SHELL Ø${fmtU(spec.shellIdMm, spec.unit)}", cx, cy - shellR - 16f * s, s)
        drawLabelChip(c, "${spec.tubeCount} TUBES | P=${fmtU(spec.tubePitchMm, spec.unit)}", cx, cy + shellR + 20f * s, s)
    }

    private fun drawFlange(c: Canvas, spec: DrawingSpec.FlangeDrawing, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        val outerR = min(cw, ch) * 0.38f
        val scale = outerR / (spec.odMm / 2.0).toFloat().coerceAtLeast(1f)
        val bcdR = (spec.bcdMm / 2.0).toFloat() * scale
        val idR = (spec.idMm / 2.0).toFloat() * scale
        val holeR = ((spec.boltHoleDiaMm / 2.0).toFloat() * scale).coerceAtLeast(3.5f * s)

        c.drawCircle(cx, cy, outerR, fillSteelPaint)
        c.drawCircle(cx, cy, outerR, inkPaint)
        if (idR > 1f) {
            c.drawCircle(cx, cy, idR, bgPaint)
            c.drawCircle(cx, cy, idR, inkPaint)
        }
        c.drawCircle(cx, cy, bcdR, centerPaint)
        c.drawLine(cx - outerR - 12f * s, cy, cx + outerR + 12f * s, cy, centerPaint)
        c.drawLine(cx, cy - outerR - 12f * s, cx, cy + outerR + 12f * s, centerPaint)

        val step = 360.0 / spec.boltCount.coerceAtLeast(1)
        for (i in 0 until spec.boltCount) {
            val a = UnitMath.degToRad(step / 2.0 + i * step)
            val hx = cx + bcdR * cos(a).toFloat()
            val hy = cy + bcdR * sin(a).toFloat()
            c.drawCircle(hx, hy, holeR, bgPaint)
            c.drawCircle(hx, hy, holeR, inkPaint)
        }
        drawLabelChip(c, "OD ${fmtU(spec.odMm, spec.unit)}", cx, cy - outerR - 16f * s, s)
        drawLabelChip(c, "BCD ${fmtU(spec.bcdMm, spec.unit)} | ${spec.boltCount}×Ø${fmtU(spec.boltHoleDiaMm, spec.unit)}", cx, cy + outerR + 18f * s, s)
    }

    private fun drawNozzle(c: Canvas, spec: DrawingSpec.NozzleTemplate, left: Float, top: Float, cw: Float, ch: Float, s: Float) {
        val maxX = spec.saddleCurve.maxOfOrNull { it.x }?.coerceAtLeast(1.0) ?: 1.0
        val maxY = spec.saddleCurve.maxOfOrNull { it.y }?.coerceAtLeast(1.0) ?: 1.0
        val tplW = cw * 0.56f; val tplH = ch * 0.50f
        val sx = left + 8f * s; val baseY = top + ch * 0.78f
        val p = Path().apply {
            moveTo(sx, baseY)
            spec.saddleCurve.forEach { pt ->
                lineTo(sx + (pt.x / maxX).toFloat() * tplW, baseY - (pt.y / maxY).toFloat() * tplH)
            }
            lineTo(sx + tplW, baseY); close()
        }
        c.drawPath(p, fillSteelPaint); c.drawPath(p, inkPaint)
        drawDimLine(c, sx, baseY, sx + tplW, baseY, "C=${fmtU(maxX, spec.unit)}", 22f * s, s)
        drawLabelChip(c, "SADDLE CUT", sx + tplW / 2f, baseY - tplH - 14f * s, s)

        // Repad + Nozzle opening concentric ellipses
        val ecx = left + cw * 0.80f; val ecy = top + ch * 0.50f
        val padR = cw * 0.16f
        val nozR = padR * (spec.nozzleOdMm / spec.repadOdMm.coerceAtLeast(spec.nozzleOdMm)).toFloat()
        c.drawCircle(ecx, ecy, padR, fillSteelPaint)
        c.drawCircle(ecx, ecy, padR, inkPaint)
        c.drawCircle(ecx, ecy, nozR, bgPaint)
        c.drawCircle(ecx, ecy, nozR, cutDashPaint)
        drawLabelChip(c, "REPAD", ecx, ecy - padR - 14f * s, s)
        drawLabelChip(c, "${fmtU(spec.openingMajorMm, spec.unit)}", ecx, ecy + padR + 18f * s, s)
    }

    private fun drawCoil(c: Canvas, spec: DrawingSpec.SpiralCoilDrawing, cx: Float, cy: Float, cw: Float, ch: Float, s: Float) {
        val maxR = min(cw, ch) * 0.38f
        if (spec.isCylindrical) {
            val turns = spec.turns.toInt().coerceIn(3, 12)
            val w = cw * 0.65f; val h = ch * 0.42f
            val l = cx - w / 2f; val stepX = w / turns
            val p = Path()
            for (i in 0..turns * 24) {
                val frac = i.toFloat() / (turns * 24)
                val x = l + frac * w
                val y = cy + sin(frac * turns * 2.0 * PI).toFloat() * (h / 2f)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            inkPaint.strokeWidth = 3f * s
            c.drawPath(p, inkPaint)
            inkPaint.strokeWidth = 2f * s
            c.drawLine(l - 12f * s, cy, l + w + 12f * s, cy, centerPaint)
            drawLabelChip(c, "${UnitMath.format(spec.turns, 1)} TURNS | L=${UnitMath.format(spec.totalLenMm / 1000.0, 2)} m", cx, cy - h / 2f - 18f * s, s)
        } else {
            val innerR = (maxR * (spec.idMm / spec.odMm.coerceAtLeast(1.0)).toFloat()).coerceIn(maxR * 0.18f, maxR * 0.85f)
            val turns = spec.turns.coerceIn(2.0, 14.0)
            val p = Path()
            val totalSteps = (turns * 32).toInt()
            for (i in 0..totalSteps) {
                val t = i.toDouble() / totalSteps
                val r = innerR + (maxR - innerR) * t
                val a = t * turns * 2.0 * PI
                val x = cx + (r * cos(a)).toFloat()
                val y = cy + (r * sin(a)).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            c.drawCircle(cx, cy, innerR, centerPaint)
            c.drawPath(p, inkPaint)
            drawLabelChip(c, "ID ${fmtU(spec.idMm, spec.unit)} → OD ${fmtU(spec.odMm, spec.unit)}", cx, cy - maxR - 16f * s, s)
            drawLabelChip(c, "L=${UnitMath.format(spec.totalLenMm / 1000.0, 2)} m", cx, cy + maxR + 18f * s, s)
        }
    }

    private fun drawDimLine(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, label: String, offset: Float, s: Float, vertical: Boolean = false) {
        if (vertical) {
            val dx = x1 + offset
            c.drawLine(x1, y1, dx, y1, thinInkPaint)
            c.drawLine(x2, y2, dx, y2, thinInkPaint)
            c.drawLine(dx, y1, dx, y2, dimPaint)
            c.save()
            c.rotate(-90f, dx - 6f * s, (y1 + y2) / 2f)
            drawLabelChip(c, label, dx - 6f * s, (y1 + y2) / 2f, s)
            c.restore()
        } else {
            val dy = y1 + offset
            c.drawLine(x1, y1, x1, dy, thinInkPaint)
            c.drawLine(x2, y2, x2, dy, thinInkPaint)
            c.drawLine(x1, dy, x2, dy, dimPaint)
            drawArrowHead(c, x1, dy, 1f, s)
            drawArrowHead(c, x2, dy, -1f, s)
            drawLabelChip(c, label, (x1 + x2) / 2f, dy - 4f * s, s)
        }
    }

    private fun drawArrowHead(c: Canvas, x: Float, y: Float, dir: Float, s: Float) {
        val len = 6f * s
        c.drawLine(x, y, x + dir * len, y - len * 0.45f, dimPaint)
        c.drawLine(x, y, x + dir * len, y + len * 0.45f, dimPaint)
    }

    private fun drawLabelChip(c: Canvas, text: String, x: Float, y: Float, s: Float) {
        val w = dimTextPaint.measureText(text)
        val h = dimTextPaint.textSize
        c.drawRoundRect(RectF(x - w / 2f - 4f * s, y - h + 2f * s, x + w / 2f + 4f * s, y + 4f * s), 4f * s, 4f * s, badgeBgPaint)
        c.drawText(text, x, y, dimTextPaint)
    }

    private fun fmtU(mm: Double, unit: LengthUnit): String =
        "${UnitMath.format(UnitMath.fromMm(mm, unit), 1)}${unit.code}"
}
