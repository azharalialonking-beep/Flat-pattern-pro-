package com.example.calculations

import com.example.model.*
import kotlin.math.*

object TankSheetWeightEngine {

    fun calculateTank(
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val aIn = UnitMath.parsePositive(inputs["dim_a"])
            ?: return CalcOutput.Error("Enter a valid primary dimension (diameter / length).", "صحیح بنیادی پیمائش درج کریں۔")
        val bIn = UnitMath.parsePositive(inputs["dim_b"]) ?: aIn
        val hIn = UnitMath.parsePositive(inputs["height"])
            ?: return CalcOutput.Error("Enter a valid vertical height / length.", "صحیح اونچائی یا لمبائی درج کریں۔")
        val coneHIn = UnitMath.parseNonNegative(inputs["bottom_h"]) ?: 0.0
        val tIn = UnitMath.parseNonNegative(inputs["thickness"]) ?: 0.0

        val A = UnitMath.toMm(aIn, unit)
        val B = if (mode == "square" || mode == "cyl_vert" || mode == "cyl_horiz" || mode == "conical" || mode == "conical_bottom" || mode == "circ_hopper") A else UnitMath.toMm(bIn, unit)
        val H = UnitMath.toMm(hIn, unit)
        val Hb = UnitMath.toMm(coneHIn, unit)
        val t = UnitMath.toMm(tIn, unit)

        var volumeMm3 = 0.0
        var bottomAreaMm2 = 0.0
        var sideAreaMm2 = 0.0
        var roofAreaMm2 = 0.0
        var plateNoteEn = ""
        var plateNoteUr = ""

        when (mode) {
            "rectangular", "square" -> {
                volumeMm3 = A * B * H
                bottomAreaMm2 = A * B
                roofAreaMm2 = A * B
                sideAreaMm2 = 2.0 * (A + B) * H
                plateNoteEn = "Cut sheets: 2×(${UnitMath.format(UnitMath.fromMm(A, unit), 1)}×${UnitMath.format(UnitMath.fromMm(H, unit), 1)}), 2×(${UnitMath.format(UnitMath.fromMm(B, unit), 1)}×${UnitMath.format(UnitMath.fromMm(H, unit), 1)}), 2×(${UnitMath.format(UnitMath.fromMm(A, unit), 1)}×${UnitMath.format(UnitMath.fromMm(B, unit), 1)}) ${unit.code}"
                plateNoteUr = "شیٹس: 2×(${UnitMath.format(UnitMath.fromMm(A, unit), 1)}×${UnitMath.format(UnitMath.fromMm(H, unit), 1)}) اور 2×(${UnitMath.format(UnitMath.fromMm(B, unit), 1)}×${UnitMath.format(UnitMath.fromMm(H, unit), 1)})"
            }
            "cyl_vert", "cyl_horiz" -> {
                val r = A / 2.0
                volumeMm3 = PI * r * r * H
                bottomAreaMm2 = PI * r * r
                roofAreaMm2 = PI * r * r
                sideAreaMm2 = PI * A * H
                plateNoteEn = "Shell plate cut: ${UnitMath.format(UnitMath.fromMm(PI * A, unit), 1)} × ${UnitMath.format(UnitMath.fromMm(H, unit), 1)} ${unit.code}"
                plateNoteUr = "شیل پلیٹ کٹ: ${UnitMath.format(UnitMath.fromMm(PI * A, unit), 1)} × ${UnitMath.format(UnitMath.fromMm(H, unit), 1)} ${unit.code}"
            }
            "conical" -> {
                val r = A / 2.0
                val s = sqrt(r * r + H * H)
                volumeMm3 = (PI * r * r * H) / 3.0
                sideAreaMm2 = PI * r * s
                roofAreaMm2 = PI * r * r
                plateNoteEn = "Cone slant height: ${UnitMath.format(UnitMath.fromMm(s, unit), 1)} ${unit.code}"
                plateNoteUr = "کون ترچھی اونچائی: ${UnitMath.format(UnitMath.fromMm(s, unit), 1)} ${unit.code}"
            }
            "conical_bottom" -> {
                val r = A / 2.0
                val coneH = if (Hb > 0) Hb else A * 0.4
                val s = sqrt(r * r + coneH * coneH)
                volumeMm3 = PI * r * r * H + (PI * r * r * coneH) / 3.0
                sideAreaMm2 = PI * A * H
                bottomAreaMm2 = PI * r * s
                roofAreaMm2 = PI * r * r
                plateNoteEn = "Shell + conical bottom slant ${UnitMath.format(UnitMath.fromMm(s, unit), 1)} ${unit.code}"
                plateNoteUr = "شیل اور مخروطی پیندہ، ترچھی اونچائی ${UnitMath.format(UnitMath.fromMm(s, unit), 1)} ${unit.code}"
            }
            "rect_hopper" -> {
                val topA = A
                val topB = B
                val botA = (A * 0.35).coerceAtLeast(50.0)
                val botB = (B * 0.35).coerceAtLeast(50.0)
                val a1 = topA * topB
                val a2 = botA * botB
                volumeMm3 = (H / 3.0) * (a1 + a2 + sqrt(a1 * a2))
                val s1 = sqrt(H * H + ((topB - botB) / 2.0).pow(2))
                val s2 = sqrt(H * H + ((topA - botA) / 2.0).pow(2))
                sideAreaMm2 = 2.0 * (topA + botA) / 2.0 * s1 + 2.0 * (topB + botB) / 2.0 * s2
                bottomAreaMm2 = a2
                roofAreaMm2 = a1
                plateNoteEn = "4 trapezoid hopper plates (approx. outlet 35% of top)."
                plateNoteUr = "4 ٹریپیزائڈ ہاپر پلیٹس۔"
            }
            "circ_hopper", "frustum" -> {
                val R = A / 2.0
                val r = if (Hb > 0 && Hb < A) Hb / 2.0 else R * 0.35
                volumeMm3 = (PI * H / 3.0) * (R * R + R * r + r * r)
                val s = sqrt(H * H + (R - r).pow(2))
                sideAreaMm2 = PI * (R + r) * s
                bottomAreaMm2 = PI * r * r
                roofAreaMm2 = PI * R * R
                plateNoteEn = "Frustum shell slant: ${UnitMath.format(UnitMath.fromMm(s, unit), 1)} ${unit.code}"
                plateNoteUr = "فرسٹم شیل ترچھی اونچائی: ${UnitMath.format(UnitMath.fromMm(s, unit), 1)} ${unit.code}"
            }
        }

        val totalAreaMm2 = bottomAreaMm2 + sideAreaMm2 + roofAreaMm2
        val totalAreaM2 = totalAreaMm2 * 1e-6
        val volumeM3 = volumeMm3 * 1e-9
        val litres = volumeM3 * 1000.0
        val weightKg = totalAreaM2 * (t / 1000.0) * densityKgM3

        val modeTitle = when (mode) {
            "square" -> "Square Tank" to "مربع ٹینک"
            "cyl_vert" -> "Vertical Cylindrical Tank" to "عمودی گول ٹینک"
            "cyl_horiz" -> "Horizontal Cylindrical Tank" to "افقی گول ٹینک"
            "conical" -> "Conical Tank" to "مخروطی ٹینک"
            "conical_bottom" -> "Conical Bottom Tank" to "مخروطی پیندے والا ٹینک"
            "rect_hopper" -> "Rectangular Hopper" to "مستطیل ہاپر"
            "circ_hopper" -> "Circular Hopper" to "گول ہاپر"
            "frustum" -> "Frustum Tank" to "فرسٹم ٹینک"
            else -> "Rectangular Tank" to "مستطیل ٹینک"
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.TANK,
                titleEn = "Tank Fabrication Calculator",
                titleUr = "ٹینک فیبریکیشن کیلکولیٹر",
                modeLabelEn = modeTitle.first,
                modeLabelUr = modeTitle.second,
                isExactOverall = mode != "rect_hopper" && t == 0.0,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Dim A / Ø" to "${UnitMath.format(aIn, decimals)} ${unit.code}",
                    "Height / L" to "${UnitMath.format(hIn, decimals)} ${unit.code}",
                    "Thickness" to "${UnitMath.format(tIn, decimals)} ${unit.code}"
                ),
                results = buildList {
                    add(ResultItem("Water Capacity", "پانی کی گنجائش", UnitMath.format(litres, 1), "Litres", isPrimary = true))
                    add(ResultItem("Volume", "حجم", UnitMath.format(volumeM3, 3), "m³", isPrimary = true))
                    add(ResultItem("Total Sheet Area", "کل شیٹ رقبہ", UnitMath.format(totalAreaM2, 3), "m²", isPrimary = true))
                    if (t > 0) add(ResultItem("Est. Tank Weight", "تخمینی وزن", UnitMath.format(weightKg, 1), "kg", isExact = false))
                    add(ResultItem("Bottom Plate Area", "پیندے کا رقبہ", UnitMath.format(bottomAreaMm2 * 1e-6, 3), "m²"))
                    add(ResultItem("Side / Shell Area", "سائیڈ / شیل رقبہ", UnitMath.format(sideAreaMm2 * 1e-6, 3), "m²"))
                    add(ResultItem("Roof / Top Area", "چھت / اوپری رقبہ", UnitMath.format(roofAreaMm2 * 1e-6, 3), "m²"))
                },
                steps = listOf(
                    CalcStep("Volume", "حجم", "V = Tank Geometry (m³)", "Dimensions converted to mm", "${UnitMath.format(volumeM3, 4)} m³"),
                    CalcStep("Litres", "لیٹرز", "L = V × 1000", "${UnitMath.format(volumeM3, 4)} × 1000", "${UnitMath.format(litres, 1)} L"),
                    CalcStep("Sheet Weight", "شیٹ وزن", "W = A × t × ρ", "${UnitMath.format(totalAreaM2, 3)} × ${UnitMath.format(t / 1000.0, 4)} × ${UnitMath.format(densityKgM3, 0)}", "${UnitMath.format(weightKg, 1)} kg")
                ),
                drawingSpec = DrawingSpec.TankSchematic(mode, A, B, H, Hb, litres, unit),
                notesEn = plateNoteEn,
                notesUr = plateNoteUr
            )
        )
    }

    fun calculateSheetMetal(
        inputs: Map<String, String>,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val partLenIn = UnitMath.parsePositive(inputs["part_len"])
            ?: return CalcOutput.Error("Enter a valid part length.", "صحیح پارٹ لمبائی درج کریں۔")
        val partWidIn = UnitMath.parsePositive(inputs["part_wid"])
            ?: return CalcOutput.Error("Enter a valid part width.", "صحیح پارٹ چوڑائی درج کریں۔")
        val thickIn = UnitMath.parsePositive(inputs["thickness"])
            ?: return CalcOutput.Error("Enter a valid sheet thickness.", "صحیح شیٹ تھکنس درج کریں۔")
        val sheetLenIn = UnitMath.parsePositive(inputs["sheet_len"]) ?: partLenIn * 2.0
        val sheetWidIn = UnitMath.parsePositive(inputs["sheet_wid"]) ?: partWidIn * 2.0
        val bendAngle = (UnitMath.parseDouble(inputs["angle"]) ?: 90.0).coerceIn(1.0, 179.0)
        val innerRIn = UnitMath.parseNonNegative(inputs["radius"]) ?: thickIn
        val kFactor = (UnitMath.parseDouble(inputs["k_factor"]) ?: material.defaultKFactor).coerceIn(0.05, 0.95)

        val pL = UnitMath.toMm(partLenIn, unit)
        val pW = UnitMath.toMm(partWidIn, unit)
        val t = UnitMath.toMm(thickIn, unit)
        val sL = UnitMath.toMm(sheetLenIn, unit)
        val sW = UnitMath.toMm(sheetWidIn, unit)
        val ir = UnitMath.toMm(innerRIn, unit)

        val partAreaM2 = pL * pW * 1e-6
        val sheetAreaM2 = sL * sW * 1e-6
        val partWeightKg = partAreaM2 * (t / 1000.0) * densityKgM3
        val sheetWeightKg = sheetAreaM2 * (t / 1000.0) * densityKgM3
        val cutLengthMm = 2.0 * (pL + pW)

        // Check both orientations for nesting yield
        val fitNormal = floor(sL / pL).toInt().coerceAtLeast(0) * floor(sW / pW).toInt().coerceAtLeast(0)
        val fitRot = floor(sL / pW).toInt().coerceAtLeast(0) * floor(sW / pL).toInt().coerceAtLeast(0)
        val bestCount = max(fitNormal, fitRot)
        val utilization = if (sheetAreaM2 > 0) (bestCount * partAreaM2 / sheetAreaM2 * 100.0).coerceAtMost(100.0) else 0.0
        val wastage = (100.0 - utilization).coerceAtLeast(0.0)

        val rad = UnitMath.degToRad(bendAngle)
        val bendAllowance = rad * (ir + kFactor * t)
        val ossb = tan(rad / 2.0) * (ir + t)
        val bendDeduction = 2.0 * ossb - bendAllowance
        val neutralAxis = ir + kFactor * t

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.SHEET_METAL,
                titleEn = "Sheet Metal Calculator",
                titleUr = "شیٹ میٹل کیلکولیٹر",
                modeLabelEn = "Bend, Weight & Nesting Yield",
                modeLabelUr = "بینڈ، وزن اور نیسٹنگ",
                isExactOverall = false,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Part" to "${UnitMath.format(partLenIn, 1)} × ${UnitMath.format(partWidIn, 1)} ${unit.code}",
                    "Stock Sheet" to "${UnitMath.format(sheetLenIn, 1)} × ${UnitMath.format(sheetWidIn, 1)} ${unit.code}",
                    "Thickness" to "${UnitMath.format(thickIn, 2)} ${unit.code}",
                    "K-Factor" to UnitMath.format(kFactor, 3)
                ),
                results = listOf(
                    ResultItem("Part Weight", "پارٹ کا وزن", UnitMath.format(partWeightKg, decimals), "kg", isPrimary = true),
                    ResultItem("Sheet Utilization", "شیٹ استعمال", UnitMath.format(utilization, 1), "%", isPrimary = true),
                    ResultItem("Parts Per Sheet", "فی شیٹ تعداد", "$bestCount", "pcs", isPrimary = true),
                    ResultItem("Material Wastage", "ضیاع", UnitMath.format(wastage, 1), "%"),
                    ResultItem("Part Area", "پارٹ رقبہ", UnitMath.format(partAreaM2, 4), "m²"),
                    ResultItem("Stock Sheet Weight", "پوری شیٹ کا وزن", UnitMath.format(sheetWeightKg, decimals), "kg"),
                    ResultItem("Perimeter Cut Length", "کٹنگ لمبائی", UnitMath.format(UnitMath.fromMm(cutLengthMm, unit), decimals), unit.code),
                    ResultItem("Bend Allowance (BA)", "بینڈ الاؤنس", UnitMath.format(UnitMath.fromMm(bendAllowance, unit), decimals), unit.code),
                    ResultItem("Bend Deduction (BD)", "بینڈ ڈیڈکشن", UnitMath.format(UnitMath.fromMm(bendDeduction, unit), decimals), unit.code),
                    ResultItem("Neutral Axis Radius", "نیوٹرل ایکسس رداس", UnitMath.format(UnitMath.fromMm(neutralAxis, unit), decimals), unit.code)
                ),
                steps = listOf(
                    CalcStep("Part Area", "پارٹ رقبہ", "A = L × W × 10⁻⁶", "${UnitMath.format(pL, 1)} × ${UnitMath.format(pW, 1)} × 10⁻⁶", "${UnitMath.format(partAreaM2, 4)} m²"),
                    CalcStep("Bend Allowance", "بینڈ الاؤنس", "BA = rad(θ) × (R + K·t)", "${UnitMath.format(rad, 4)} × ${UnitMath.format(neutralAxis, 2)}", "${UnitMath.format(bendAllowance, 3)} mm"),
                    CalcStep("Utilization", "استعمال", "η = (N × A_part / A_sheet) × 100%", "($bestCount × ${UnitMath.format(partAreaM2, 3)} / ${UnitMath.format(sheetAreaM2, 3)}) × 100", "${UnitMath.format(utilization, 1)}%")
                ),
                drawingSpec = DrawingSpec.SheetLayout(pL, pW, sL, sW, bestCount, utilization, bendAllowance, unit)
            )
        )
    }

    fun calculateWeight(
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val aIn = UnitMath.parsePositive(inputs["dim_a"])
            ?: return CalcOutput.Error("Enter a valid primary dimension.", "صحیح بنیادی پیمائش درج کریں۔")
        val bIn = UnitMath.parseNonNegative(inputs["dim_b"]) ?: 0.0
        val tIn = UnitMath.parseNonNegative(inputs["thickness"]) ?: 0.0
        val lenIn = UnitMath.parsePositive(inputs["length"]) ?: 1.0
        val qty = (UnitMath.parseDouble(inputs["qty"])?.toInt() ?: 1).coerceAtLeast(1)

        val A = UnitMath.toMm(aIn, unit)
        val B = UnitMath.toMm(bIn, unit)
        val t = UnitMath.toMm(tIn, unit)
        val L = UnitMath.toMm(lenIn, unit)

        val areaMm2: Double = when (mode) {
            "round_pipe" -> {
                if (t * 2.0 >= A || t <= 0) return CalcOutput.Error("Wall thickness must be > 0 and < OD/2.", "وال تھکنس صفر سے زیادہ اور قطر کے نصف سے کم ہونی چاہیے۔")
                PI / 4.0 * (A * A - (A - 2 * t).pow(2))
            }
            "square_pipe" -> {
                if (t * 2.0 >= A || t <= 0) return CalcOutput.Error("Wall thickness must be > 0 and < side/2.", "وال تھکنس کم ہونی چاہیے۔")
                A * A - (A - 2 * t).pow(2)
            }
            "rect_pipe" -> {
                if (B <= 0 || t <= 0 || t * 2 >= min(A, B)) return CalcOutput.Error("Enter valid width & wall thickness.", "صحیح چوڑائی اور موٹائی درج کریں۔")
                A * B - (A - 2 * t) * (B - 2 * t)
            }
            "round_plate" -> {
                if (t <= 0) return CalcOutput.Error("Enter plate thickness > 0.", "پلیٹ کی موٹائی درج کریں۔")
                return finishPlateWeight("Round Plate", "گول پلیٹ", PI / 4.0 * A * A * t, qty, A, t, unit, material, densityKgM3, decimals, "circle")
            }
            "square_plate" -> {
                if (t <= 0) return CalcOutput.Error("Enter plate thickness > 0.", "پلیٹ کی موٹائی درج کریں۔")
                return finishPlateWeight("Square Plate", "مربع پلیٹ", A * A * t, qty, A, t, unit, material, densityKgM3, decimals, "square")
            }
            "rect_plate", "sheet" -> {
                if (B <= 0 || t <= 0) return CalcOutput.Error("Enter width and thickness > 0.", "چوڑائی اور موٹائی درج کریں۔")
                return finishPlateWeight("Rectangular Plate / Sheet", "مستطیل پلیٹ / شیٹ", A * B * t, qty, A, B, unit, material, densityKgM3, decimals, "rect")
            }
            "round_bar" -> PI / 4.0 * A * A
            "flat_bar" -> {
                if (t <= 0) return CalcOutput.Error("Enter bar thickness > 0.", "بار کی موٹائی درج کریں۔")
                A * t
            }
            "angle" -> {
                val legB = if (B > 0) B else A
                if (t <= 0 || t >= min(A, legB)) return CalcOutput.Error("Enter valid angle thickness.", "صحیح اینگل تھکنس درج کریں۔")
                t * (A + legB - t)
            }
            "channel" -> {
                val flange = if (B > 0) B else A * 0.5
                if (t <= 0) return CalcOutput.Error("Enter web/flange thickness.", "تھکنس درج کریں۔")
                t * (A + 2.0 * (flange - t))
            }
            "ibeam" -> {
                val flange = if (B > 0) B else A * 0.55
                if (t <= 0) return CalcOutput.Error("Enter average flange/web thickness.", "تھکنس درج کریں۔")
                t * (2.0 * flange + (A - 2.0 * t))
            }
            else -> A * max(t, 1.0) // custom area * length
        }

        val singleVolM3 = areaMm2 * L * 1e-9
        val singleKg = singleVolM3 * densityKgM3
        val totalKg = singleKg * qty
        val grams = totalKg * 1000.0
        val tonnes = totalKg / 1000.0

        val modeTitle = when (mode) {
            "round_pipe" -> "Round Pipe" to "گول پائپ"
            "square_pipe" -> "Square Hollow Section" to "مربع پائپ"
            "rect_pipe" -> "Rectangular Hollow Section" to "مستطیل پائپ"
            "round_bar" -> "Round Bar" to "گول بار"
            "flat_bar" -> "Flat Bar" to "فلیٹ بار"
            "angle" -> "L-Angle Steel" to "ایل اینگل"
            "channel" -> "C-Channel" to "چینل"
            "ibeam" -> "I-Beam" to "آئی بیم"
            else -> "Custom Cross-Section" to "مخصوص شکل"
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.WEIGHT,
                titleEn = "Material Weight Calculator",
                titleUr = "میٹریل وزن کیلکولیٹر",
                modeLabelEn = modeTitle.first,
                modeLabelUr = modeTitle.second,
                isExactOverall = mode != "ibeam" && mode != "channel",
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Shape" to modeTitle.first,
                    "Size A" to "${UnitMath.format(aIn, decimals)} ${unit.code}",
                    "Length" to "${UnitMath.format(lenIn, decimals)} ${unit.code}",
                    "Qty" to "$qty"
                ),
                results = listOf(
                    ResultItem("Total Weight (kg)", "کل وزن (کلوگرام)", UnitMath.format(totalKg, decimals), "kg", isPrimary = true),
                    ResultItem("Weight (grams)", "وزن (گرام)", UnitMath.format(grams, 1), "g"),
                    ResultItem("Weight (tonnes)", "وزن (ٹن)", UnitMath.formatSmart(tonnes, 4), "t"),
                    ResultItem("Single Piece Weight", "ایک پیس کا وزن", UnitMath.format(singleKg, decimals), "kg"),
                    ResultItem("Linear Weight", "فی میٹر وزن", UnitMath.format(singleKg / (L / 1000.0), decimals), "kg/m"),
                    ResultItem("Cross-Section Area", "کراس سیکشن رقبہ", UnitMath.format(areaMm2, 1), "mm²")
                ),
                steps = listOf(
                    CalcStep("Section Area", "سیکشن رقبہ", "A_s = profile geometry", "${modeTitle.first}", "${UnitMath.format(areaMm2, 2)} mm²"),
                    CalcStep("Volume", "حجم", "V = A_s × L × 10⁻⁹", "${UnitMath.format(areaMm2, 1)} × ${UnitMath.format(L, 1)} × 10⁻⁹", "${UnitMath.formatSmart(singleVolM3, 5)} m³"),
                    CalcStep("Total Weight", "کل وزن", "W = V × ρ × Qty", "${UnitMath.formatSmart(singleVolM3, 5)} × ${UnitMath.format(densityKgM3, 0)} × $qty", "${UnitMath.format(totalKg, 2)} kg")
                ),
                drawingSpec = DrawingSpec.ShapeCrossSection(
                    mode, "A=${UnitMath.format(aIn, 1)}", "B=${UnitMath.format(bIn, 1)}", "t=${UnitMath.format(tIn, 1)}",
                    A, if (B > 0) B else A, t, "${UnitMath.format(totalKg, 2)} kg"
                )
            )
        )
    }

    private fun finishPlateWeight(
        en: String, ur: String, volMm3: Double, qty: Int, aMm: Double, bMm: Double,
        unit: LengthUnit, material: MaterialPreset, densityKgM3: Double, decimals: Int, shape: String
    ): CalcOutput {
        val singleKg = volMm3 * 1e-9 * densityKgM3
        val totalKg = singleKg * qty
        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.WEIGHT,
                titleEn = "Material Weight Calculator",
                titleUr = "میٹریل وزن کیلکولیٹر",
                modeLabelEn = en,
                modeLabelUr = ur,
                isExactOverall = true,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf("Plate" to en, "Qty" to "$qty"),
                results = listOf(
                    ResultItem("Total Weight (kg)", "کل وزن (کلوگرام)", UnitMath.format(totalKg, decimals), "kg", isPrimary = true),
                    ResultItem("Weight (grams)", "وزن (گرام)", UnitMath.format(totalKg * 1000.0, 1), "g"),
                    ResultItem("Weight (tonnes)", "وزن (ٹن)", UnitMath.formatSmart(totalKg / 1000.0, 4), "t"),
                    ResultItem("Single Piece Weight", "ایک پیس کا وزن", UnitMath.format(singleKg, decimals), "kg")
                ),
                steps = listOf(
                    CalcStep("Plate Weight", "پلیٹ وزن", "W = Volume × ρ × Qty", "${UnitMath.formatSmart(volMm3 * 1e-9, 5)} × ${UnitMath.format(densityKgM3, 0)} × $qty", "${UnitMath.format(totalKg, 2)} kg")
                ),
                drawingSpec = DrawingSpec.ShapeCrossSection(shape, "A", "B", "t", aMm, bMm, 0.0, "${UnitMath.format(totalKg, 2)} kg")
            )
        )
    }

    fun calculateVolumeOrSurface(
        calculatorId: CalculatorId,
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val aIn = UnitMath.parsePositive(inputs["dim_a"])
            ?: return CalcOutput.Error("Enter a valid primary dimension.", "صحیح بنیادی پیمائش درج کریں۔")
        val bIn = UnitMath.parseNonNegative(inputs["dim_b"]) ?: 0.0
        val hIn = UnitMath.parseNonNegative(inputs["height"]) ?: aIn
        val paintCoverageM2L = (UnitMath.parseDouble(inputs["coverage"]) ?: 10.0).coerceAtLeast(1.0)

        val A = UnitMath.toMm(aIn, unit)
        val B = if (bIn > 0) UnitMath.toMm(bIn, unit) else A
        val H = if (hIn > 0) UnitMath.toMm(hIn, unit) else A

        var volMm3 = 0.0
        var areaMm2 = 0.0
        var formulaV = ""
        var formulaA = ""

        when (mode) {
            "cylinder" -> {
                val r = A / 2.0
                volMm3 = PI * r * r * H
                areaMm2 = 2.0 * PI * r * (r + H)
                formulaV = "V = π·r²·H"
                formulaA = "A = 2π·r·(r + H)"
            }
            "cone" -> {
                val r = A / 2.0
                val s = sqrt(r * r + H * H)
                volMm3 = PI * r * r * H / 3.0
                areaMm2 = PI * r * (r + s)
                formulaV = "V = (π·r²·H) / 3"
                formulaA = "A = π·r·(r + √(r² + H²))"
            }
            "frustum" -> {
                val R = A / 2.0
                val r = (B / 2.0).coerceAtMost(R)
                val s = sqrt(H * H + (R - r).pow(2))
                volMm3 = (PI * H / 3.0) * (R * R + R * r + r * r)
                areaMm2 = PI * (R + r) * s + PI * R * R + PI * r * r
                formulaV = "V = (πH/3)·(R² + Rr + r²)"
                formulaA = "A = π(R+r)s + πR² + πr²"
            }
            "sphere" -> {
                val r = A / 2.0
                volMm3 = (4.0 / 3.0) * PI * r.pow(3)
                areaMm2 = 4.0 * PI * r * r
                formulaV = "V = (4/3)·π·r³"
                formulaA = "A = 4·π·r²"
            }
            "hemisphere" -> {
                val r = A / 2.0
                volMm3 = (2.0 / 3.0) * PI * r.pow(3)
                areaMm2 = 3.0 * PI * r * r
                formulaV = "V = (2/3)·π·r³"
                formulaA = "A = 3·π·r² (incl. base)"
            }
            "cube" -> {
                volMm3 = A.pow(3)
                areaMm2 = 6.0 * A * A
                formulaV = "V = a³"
                formulaA = "A = 6·a²"
            }
            "prism" -> {
                volMm3 = A * B * H
                areaMm2 = 2.0 * (A * B + B * H + A * H)
                formulaV = "V = L × W × H"
                formulaA = "A = 2(LW + WH + LH)"
            }
            "pyramid" -> {
                volMm3 = (A * B * H) / 3.0
                val sA = sqrt(H * H + (B / 2.0).pow(2))
                val sB = sqrt(H * H + (A / 2.0).pow(2))
                areaMm2 = A * B + A * sA + B * sB
                formulaV = "V = (L × W × H) / 3"
                formulaA = "A = LW + L·s₁ + W·s₂"
            }
        }

        val volM3 = volMm3 * 1e-9
        val litres = volM3 * 1000.0
        val usGal = litres * 0.264172052
        val areaM2 = areaMm2 * 1e-6
        val areaFt2 = areaM2 * 10.7639104
        val paintLitres = areaM2 / paintCoverageM2L

        val isSurface = calculatorId == CalculatorId.SURFACE_AREA
        val results = if (isSurface) listOf(
            ResultItem("Total Surface Area", "کل سطحی رقبہ", UnitMath.format(areaM2, 4), "m²", isPrimary = true),
            ResultItem("Area in sq.ft", "رقبہ (مربع فٹ)", UnitMath.format(areaFt2, 2), "ft²", isPrimary = true),
            ResultItem("Paint / Coating (1 coat)", "پینٹ کا تخمینہ", UnitMath.format(paintLitres, 2), "L", isExact = false),
            ResultItem("Enclosed Volume", "اندرونی حجم", UnitMath.format(volM3, 4), "m³"),
            ResultItem("Capacity", "گنجائش", UnitMath.format(litres, 1), "L")
        ) else listOf(
            ResultItem("Volume (m³)", "حجم (کیوبک میٹر)", UnitMath.format(volM3, 4), "m³", isPrimary = true),
            ResultItem("Capacity (Litres)", "گنجائش (لیٹر)", UnitMath.format(litres, 1), "L", isPrimary = true),
            ResultItem("Capacity (US Gallons)", "گنجائش (گیلن)", UnitMath.format(usGal, 1), "gal"),
            ResultItem("Surface Area (m²)", "سطحی رقبہ", UnitMath.format(areaM2, 4), "m²"),
            ResultItem("Area (ft²)", "رقبہ (مربع فٹ)", UnitMath.format(areaFt2, 2), "ft²")
        )

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = calculatorId,
                titleEn = if (isSurface) "Surface Area Calculator" else "Volume Calculator",
                titleUr = if (isSurface) "سطحی رقبہ کیلکولیٹر" else "حجم کیلکولیٹر",
                modeLabelEn = mode.replaceFirstChar { it.uppercase() },
                modeLabelUr = mode.replaceFirstChar { it.uppercase() },
                isExactOverall = !isSurface,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf("Shape" to mode, "A" to "${UnitMath.format(aIn, decimals)} ${unit.code}"),
                results = results,
                steps = listOf(
                    CalcStep("Volume Formula", "حجم کا فارمولا", formulaV, "Converted to mm → m³", "${UnitMath.format(volM3, 4)} m³"),
                    CalcStep("Surface Area Formula", "رقبہ کا فارمولا", formulaA, "Converted to mm² → m²", "${UnitMath.format(areaM2, 4)} m²")
                ),
                drawingSpec = DrawingSpec.ShapeCrossSection(
                    mode, "A=${UnitMath.format(aIn, 1)}", "B=${UnitMath.format(bIn, 1)}", "H=${UnitMath.format(hIn, 1)}",
                    A, B, H, if (isSurface) "${UnitMath.format(areaM2, 3)} m²" else "${UnitMath.format(litres, 1)} L"
                )
            )
        )
    }
}
