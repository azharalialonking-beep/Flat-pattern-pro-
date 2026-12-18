package com.example.calculations

import com.example.model.*
import kotlin.math.*

object IndustrialModulesEngine {

    fun calculateHeatExchanger(
        inputs: Map<String, String>,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val shellIdIn = UnitMath.parsePositive(inputs["shell_id"])
            ?: return CalcOutput.Error("Enter a valid shell inside diameter.", "شیل کا اندرونی قطر درج کریں۔")
        val shellThickIn = UnitMath.parsePositive(inputs["shell_t"]) ?: 0.0
        val shellLenIn = UnitMath.parsePositive(inputs["shell_len"])
            ?: return CalcOutput.Error("Enter a valid shell length.", "شیل کی لمبائی درج کریں۔")
        val tubeOdIn = UnitMath.parsePositive(inputs["tube_od"])
            ?: return CalcOutput.Error("Enter a valid tube outside diameter.", "ٹیوب کا قطر درج کریں۔")
        val tubeThickIn = UnitMath.parsePositive(inputs["tube_t"]) ?: 0.0
        val tubeCount = (UnitMath.parseDouble(inputs["tube_count"])?.toInt() ?: 1)
        val tubeLenIn = UnitMath.parsePositive(inputs["tube_len"]) ?: shellLenIn
        val pitchIn = UnitMath.parsePositive(inputs["tube_pitch"]) ?: (tubeOdIn * 1.25)

        val shellId = UnitMath.toMm(shellIdIn, unit)
        val shellT = UnitMath.toMm(shellThickIn, unit)
        val shellL = UnitMath.toMm(shellLenIn, unit)
        val tubeOd = UnitMath.toMm(tubeOdIn, unit)
        val tubeT = UnitMath.toMm(tubeThickIn, unit)
        val tubeL = UnitMath.toMm(tubeLenIn, unit)
        val pitch = UnitMath.toMm(pitchIn, unit)

        if (tubeCount < 1) return CalcOutput.Error("Tube count must be at least 1.", "ٹیوبوں کی تعداد کم از کم 1 ہونی چاہیے۔")
        if (pitch < tubeOd) return CalcOutput.Error("Tube pitch must be >= tube OD.", "ٹیوب پچ ٹیوب کے قطر کے برابر یا بڑی ہونی چاہیے۔")
        if (tubeT * 2.0 >= tubeOd && tubeT > 0) return CalcOutput.Error("Tube wall thickness exceeds tube radius.", "ٹیوب تھکنس بہت زیادہ ہے۔")

        val shellOd = shellId + 2.0 * shellT
        val tubeSurfaceM2 = tubeCount * PI * tubeOd * tubeL * 1e-6
        val shellGrossVolM3 = PI / 4.0 * shellId * shellId * shellL * 1e-9
        val tubesDisplacedVolM3 = tubeCount * PI / 4.0 * tubeOd * tubeOd * tubeL * 1e-9
        val shellNetVolM3 = (shellGrossVolM3 - tubesDisplacedVolM3).coerceAtLeast(0.0)
        val shellWeightKg = UnitMath.cylinderWeightKg(shellOd, shellT, shellL, densityKgM3)
        val tubesWeightKg = tubeCount * UnitMath.cylinderWeightKg(tubeOd, tubeT, tubeL, densityKgM3)
        val tubeSheetKg = 2.0 * (PI / 4.0 * shellId * shellId - tubeCount * PI / 4.0 * tubeOd * tubeOd)
            .coerceAtLeast(0.0) * (shellT * 1.5).coerceAtLeast(10.0) * 1e-9 * densityKgM3
        val totalWeightKg = shellWeightKg + tubesWeightKg + tubeSheetKg

        // Triangular layout max theoretical fit estimate
        val maxFitEstimate = (0.78 * (shellId / pitch).pow(2)).toInt().coerceAtLeast(1)

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.HEAT_EXCHANGER,
                titleEn = "Heat Exchanger Calculator",
                titleUr = "ہیٹ ایکسچینجر کیلکولیٹر",
                modeLabelEn = "Shell & Tube Geometry",
                modeLabelUr = "شیل اور ٹیوب جیومیٹری",
                isExactOverall = false,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Shell ID" to "${UnitMath.format(shellIdIn, decimals)} ${unit.code}",
                    "Tube OD" to "${UnitMath.format(tubeOdIn, decimals)} ${unit.code}",
                    "Tubes" to "$tubeCount",
                    "Pitch" to "${UnitMath.format(pitchIn, decimals)} ${unit.code}"
                ),
                results = listOf(
                    ResultItem("Total Tube Heat Area", "کل ٹیوب سطحی رقبہ", UnitMath.format(tubeSurfaceM2, 3), "m²", isPrimary = true),
                    ResultItem("Est. Total Weight", "کل تخمینی وزن", UnitMath.format(totalWeightKg, 1), "kg", isPrimary = true, isExact = false),
                    ResultItem("Shell Net Volume", "شیل خالص حجم", UnitMath.format(shellNetVolM3 * 1000.0, 1), "L"),
                    ResultItem("Shell Gross Volume", "شیل کل حجم", UnitMath.format(shellGrossVolM3, 3), "m³"),
                    ResultItem("Shell Weight", "شیل کا وزن", UnitMath.format(shellWeightKg, 1), "kg", isExact = false),
                    ResultItem("Tubes Bundle Weight", "ٹیوب بنڈل وزن", UnitMath.format(tubesWeightKg, 1), "kg", isExact = false),
                    ResultItem("Pitch Ratio (P/d)", "پچ تناسب", UnitMath.format(pitch / tubeOd, 2), ""),
                    ResultItem("Approx. Max Tubes Fit", "تخمینی زیادہ سے زیادہ ٹیوب", "$maxFitEstimate", "pcs", isExact = false)
                ),
                steps = listOf(
                    CalcStep("Heat Transfer Area", "سطحی رقبہ", "A = N × π × d_o × L", "$tubeCount × π × ${UnitMath.format(tubeOd, 1)} × ${UnitMath.format(tubeL, 1)}", "${UnitMath.format(tubeSurfaceM2, 3)} m²"),
                    CalcStep("Shell Net Volume", "خالص حجم", "V_net = V_shell - V_tubes", "${UnitMath.format(shellGrossVolM3, 3)} - ${UnitMath.format(tubesDisplacedVolM3, 3)}", "${UnitMath.format(shellNetVolM3, 3)} m³")
                ),
                drawingSpec = DrawingSpec.HeatExchangerLayout(shellId, tubeOd, pitch, tubeCount, shellL, unit),
                notesEn = "Weight excludes nozzles, baffles, gaskets, and bolting.",
                notesUr = "اس وزن میں نوزلز، بیفلز اور بولٹس شامل نہیں ہیں۔"
            )
        )
    }

    fun calculateFlange(
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val odIn = UnitMath.parsePositive(inputs["od"])
            ?: return CalcOutput.Error("Enter a valid flange outside diameter.", "صحیح فلانج آؤٹ سائیڈ قطر درج کریں۔")
        val idIn = if (mode == "blind") 0.0 else UnitMath.parseNonNegative(inputs["id"])
            ?: return CalcOutput.Error("Enter a valid flange inside diameter.", "صحیح اندرونی قطر درج کریں۔")
        val bcdIn = UnitMath.parsePositive(inputs["bcd"])
            ?: return CalcOutput.Error("Enter a valid bolt circle diameter (BCD).", "صحیح بولٹ سرکل قطر (BCD) درج کریں۔")
        val tIn = UnitMath.parsePositive(inputs["thickness"])
            ?: return CalcOutput.Error("Enter a valid flange thickness.", "صحیح فلانج تھکنس درج کریں۔")
        val bolts = (UnitMath.parseDouble(inputs["bolts"])?.toInt() ?: 8).coerceIn(3, 64)
        val holeDiaIn = UnitMath.parsePositive(inputs["bolt_dia"])
            ?: return CalcOutput.Error("Enter a valid bolt hole diameter.", "صحیح بولٹ ہول قطر درج کریں۔")

        val od = UnitMath.toMm(odIn, unit)
        val id = UnitMath.toMm(idIn, unit)
        val bcd = UnitMath.toMm(bcdIn, unit)
        val t = UnitMath.toMm(tIn, unit)
        val holeDia = UnitMath.toMm(holeDiaIn, unit)

        if (id >= od) return CalcOutput.Error("Flange ID must be smaller than OD.", "اندرونی قطر بیرونی قطر سے کم ہونا چاہیے۔")
        if (bcd >= od || (id > 0 && bcd <= id)) return CalcOutput.Error("BCD must lie between ID and OD.", "بولٹ سرکل قطر ID اور OD کے درمیان ہونا چاہیے۔")

        val flangeAreaMm2 = PI / 4.0 * (od * od - id * id) - bolts * PI / 4.0 * holeDia * holeDia
        val weightKg = flangeAreaMm2.coerceAtLeast(0.0) * t * 1e-9 * densityKgM3
        val edgeMargin = (od - bcd - holeDia) / 2.0
        val pitchChord = bcd * sin(PI / bolts)

        val angleStep = 360.0 / bolts
        val rows = (0 until bolts).map { i ->
            val deg = angleStep / 2.0 + i * angleStep // straddle centerline
            val rad = UnitMath.degToRad(deg)
            val x = (bcd / 2.0) * cos(rad)
            val y = (bcd / 2.0) * sin(rad)
            CoordinateRow(
                "B${i + 1}",
                "${UnitMath.format(deg, 1)}°",
                UnitMath.format(UnitMath.fromMm(x, unit), decimals),
                UnitMath.format(UnitMath.fromMm(y, unit), decimals)
            )
        }

        val modeTitle = when (mode) {
            "weld_neck" -> "Weld Neck Flange" to "ویلڈ نیک فلانج"
            "blind" -> "Blind Flange" to "بلائنڈ فلانج"
            "socket_weld" -> "Socket Weld Flange" to "ساکٹ ویلڈ فلانج"
            "custom" -> "Custom Flange" to "مخصوص فلانج"
            else -> "Slip-On Flange" to "سلپ آن فلانج"
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.FLANGE,
                titleEn = "Flange Calculator",
                titleUr = "فلانج کیلکولیٹر",
                modeLabelEn = modeTitle.first,
                modeLabelUr = modeTitle.second,
                isExactOverall = true,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "OD / ID" to "${UnitMath.format(odIn, 1)} / ${UnitMath.format(idIn, 1)} ${unit.code}",
                    "BCD" to "${UnitMath.format(bcdIn, 1)} ${unit.code}",
                    "Bolts" to "$bolts × Ø${UnitMath.format(holeDiaIn, 1)} ${unit.code}"
                ),
                results = listOf(
                    ResultItem("Flange Weight", "فلانج کا وزن", UnitMath.format(weightKg, decimals), "kg", isPrimary = true, isExact = false),
                    ResultItem("Bolt Hole Chord Pitch", "بولٹ کورڈ فاصلہ", UnitMath.format(UnitMath.fromMm(pitchChord, unit), decimals), unit.code, isPrimary = true),
                    ResultItem("Angular Spacing", "زاویہ فاصلہ", UnitMath.format(angleStep, 2), "°"),
                    ResultItem("Outer Edge Margin", "بیرونی کنارے سے فاصلہ", UnitMath.format(UnitMath.fromMm(edgeMargin, unit), decimals), unit.code),
                    ResultItem("Net Face Area", "خالص سطحی رقبہ", UnitMath.format(flangeAreaMm2 * 1e-6, 4), "m²")
                ),
                steps = listOf(
                    CalcStep("Hole Chord Pitch", "کورڈ فاصلہ", "C = BCD × sin(π / N)", "${UnitMath.format(bcd, 1)} × sin(π/$bolts)", "${UnitMath.format(pitchChord, 2)} mm"),
                    CalcStep("Hole Position (x, y)", "ہول پوزیشن", "x = (BCD/2)·cos θ, y = (BCD/2)·sin θ", "Straddle centerline offset", "$bolts holes")
                ),
                drawingSpec = DrawingSpec.FlangeDrawing(od, id, bcd, bolts, holeDia, t, mode, unit),
                coordinateTable = CoordinateTable(
                    "Bolt Hole Coordinates (${unit.code})",
                    "بولٹ ہول کوآرڈینیٹس (${unit.code})",
                    "Angle", "X", "Y", rows
                ),
                notesEn = "Bolt holes shown straddling the vertical & horizontal centerlines per ASME convention.",
                notesUr = "ASME اصول کے مطابق بولٹ ہولز سینٹر لائن کے دونوں جانب تقسیم کیے گئے ہیں۔"
            )
        )
    }

    fun calculateNozzle(
        inputs: Map<String, String>,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val shellOdIn = UnitMath.parsePositive(inputs["shell_od"])
            ?: return CalcOutput.Error("Enter a valid vessel/shell OD.", "صحیح شیل آؤٹ سائیڈ قطر درج کریں۔")
        val nozOdIn = UnitMath.parsePositive(inputs["nozzle_od"])
            ?: return CalcOutput.Error("Enter a valid nozzle OD.", "صحیح نوزل قطر درج کریں۔")
        val nozTIn = UnitMath.parseNonNegative(inputs["thickness"]) ?: 0.0
        val angleDeg = (UnitMath.parseDouble(inputs["angle"]) ?: 90.0).coerceIn(20.0, 90.0)
        val repadOdIn = UnitMath.parseNonNegative(inputs["repad_od"]) ?: (nozOdIn * 1.65)
        val repadTIn = UnitMath.parseNonNegative(inputs["repad_t"]) ?: nozTIn
        val divisions = 12

        val D = UnitMath.toMm(shellOdIn, unit)
        val d = UnitMath.toMm(nozOdIn, unit)
        val t = UnitMath.toMm(nozTIn, unit)
        val repadOd = UnitMath.toMm(repadOdIn, unit).coerceAtLeast(d)
        val repadT = UnitMath.toMm(repadTIn, unit)

        if (d > D) return CalcOutput.Error("Nozzle OD cannot exceed shell OD.", "نوزل کا قطر شیل کے قطر سے بڑا نہیں ہو سکتا۔")

        val R = D / 2.0
        val r = d / 2.0
        val sinA = sin(UnitMath.degToRad(angleDeg))
        val tanA = tan(UnitMath.degToRad(angleDeg))
        val circ = PI * d
        val openingMajor = d / sinA
        val openingMinor = 2.0 * R * asin((r / R).coerceIn(0.0, 1.0))

        val repadAreaMm2 = PI / 4.0 * (repadOd * repadOd - d * d)
        val repadWeightKg = repadAreaMm2 * repadT * 1e-9 * densityKgM3

        val curve = mutableListOf<Point2D>()
        val rows = mutableListOf<CoordinateRow>()
        var maxSaddle = 0.0
        for (i in 0..divisions) {
            val deg = 360.0 * i / divisions
            val theta = UnitMath.degToRad(deg)
            val x = circ * i / divisions
            val y = (R - sqrt((R * R - (r * sin(theta)).pow(2)).coerceAtLeast(0.0))) / sinA +
                if (abs(angleDeg - 90.0) < 0.01) 0.0 else (r * (1.0 - cos(theta))) / tanA
            if (y > maxSaddle) maxSaddle = y
            curve.add(Point2D(x, y))
            rows.add(
                CoordinateRow(
                    "${deg.roundToInt()}°",
                    UnitMath.format(UnitMath.fromMm(x, unit), decimals),
                    UnitMath.format(UnitMath.fromMm(y, unit), decimals),
                    ""
                )
            )
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.NOZZLE,
                titleEn = "Nozzle Calculator",
                titleUr = "نوزل کیلکولیٹر",
                modeLabelEn = "Saddle Cut & Repad Opening",
                modeLabelUr = "سیڈل کٹ اور ری پیڈ اوپننگ",
                isExactOverall = false,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Shell OD" to "${UnitMath.format(shellOdIn, 1)} ${unit.code}",
                    "Nozzle OD" to "${UnitMath.format(nozOdIn, 1)} ${unit.code}",
                    "Angle" to "${UnitMath.format(angleDeg, 1)}°",
                    "Repad OD" to "${UnitMath.format(UnitMath.fromMm(repadOd, unit), 1)} ${unit.code}"
                ),
                results = listOf(
                    ResultItem("Shell Opening Major", "شیل اوپننگ بڑی لمبائی", UnitMath.format(UnitMath.fromMm(openingMajor, unit), decimals), unit.code, isPrimary = true),
                    ResultItem("Shell Opening Arc Minor", "شیل اوپننگ آرک چوڑائی", UnitMath.format(UnitMath.fromMm(openingMinor, unit), decimals), unit.code, isPrimary = true),
                    ResultItem("Max Saddle Depth", "سیڈل گہرائی", UnitMath.format(UnitMath.fromMm(maxSaddle, unit), decimals), unit.code),
                    ResultItem("Nozzle Circumference", "نوزل محیط", UnitMath.format(UnitMath.fromMm(circ, unit), decimals), unit.code),
                    ResultItem("Repad Ring Area", "ری پیڈ رقبہ", UnitMath.format(repadAreaMm2 * 1e-6, 4), "m²"),
                    ResultItem("Repad Weight", "ری پیڈ وزن", UnitMath.format(repadWeightKg, decimals), "kg", isExact = false)
                ),
                steps = listOf(
                    CalcStep("Opening Major", "اوپننگ لمبائی", "M = d / sin(α)", "${UnitMath.format(d, 1)} / sin(${UnitMath.format(angleDeg, 1)}°)", "${UnitMath.format(openingMajor, 2)} mm"),
                    CalcStep("Opening Arc", "اوپننگ آرک", "m = 2R·arcsin(r/R)", "2(${UnitMath.format(R, 1)})·arcsin(${UnitMath.format(r / R, 3)})", "${UnitMath.format(openingMinor, 2)} mm")
                ),
                drawingSpec = DrawingSpec.NozzleTemplate(D, d, repadOd, angleDeg, curve, openingMajor, openingMinor, unit),
                coordinateTable = CoordinateTable(
                    "Nozzle Cutting Template (${unit.code})",
                    "نوزل کٹنگ ٹیمپلیٹ (${unit.code})",
                    "Arc X", "Saddle Y", "", rows
                )
            )
        )
    }

    fun calculateCoil(
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val idIn = UnitMath.parsePositive(inputs["id"])
            ?: return CalcOutput.Error("Enter a valid inner diameter.", "صحیح اندرونی قطر درج کریں۔")
        val tIn = UnitMath.parsePositive(inputs["thickness"])
            ?: return CalcOutput.Error("Enter a valid strip thickness / pitch.", "صحیح پٹی تھکنس / پچ درج کریں۔")
        val wIn = UnitMath.parsePositive(inputs["width"])
            ?: return CalcOutput.Error("Enter a valid strip width / tube OD.", "صحیح چوڑائی درج کریں۔")
        val odInput = UnitMath.parsePositive(inputs["od"])
        val turnsInput = UnitMath.parsePositive(inputs["turns"])

        val id = UnitMath.toMm(idIn, unit)
        val t = UnitMath.toMm(tIn, unit)
        val w = UnitMath.toMm(wIn, unit)

        val isCylindrical = mode == "cylindrical"
        val totalLenMm: Double
        val turns: Double
        val od: Double

        if (isCylindrical) {
            val n = turnsInput ?: return CalcOutput.Error("Enter number of turns for cylindrical coil.", "چکروں کی تعداد درج کریں۔")
            turns = n
            od = id + 2.0 * w
            val perTurn = sqrt((PI * id).pow(2) + t.pow(2))
            totalLenMm = perTurn * n
        } else {
            if (odInput != null && odInput > idIn) {
                od = UnitMath.toMm(odInput, unit)
                turns = (od - id) / (2.0 * t)
                totalLenMm = PI * (od * od - id * id) / (4.0 * t)
            } else if (turnsInput != null) {
                turns = turnsInput
                od = id + 2.0 * turns * t
                totalLenMm = PI * turns * (id + turns * t)
            } else {
                return CalcOutput.Error(
                    "Enter either an outer diameter > ID, or number of turns.",
                    "بیرونی قطر (ID سے بڑا) یا چکروں کی تعداد درج کریں۔"
                )
            }
        }

        val stripAreaM2 = totalLenMm * w * 1e-6
        val weightKg = if (isCylindrical) {
            // Cylindrical coil using strip width as bar/tube dia estimate
            val areaMm2 = PI / 4.0 * w * w
            areaMm2 * totalLenMm * 1e-9 * densityKgM3
        } else {
            stripAreaM2 * (t / 1000.0) * densityKgM3
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.COIL,
                titleEn = "Coil Development Calculator",
                titleUr = "کوائل ڈیولپمنٹ کیلکولیٹر",
                modeLabelEn = if (isCylindrical) "Cylindrical Helical Coil" else "Spiral / Sheet Roll Coil",
                modeLabelUr = if (isCylindrical) "سلنڈریکل ہیلیکل کوائل" else "اسپائرل / شیٹ رول کوائل",
                isExactOverall = false,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Inner Ø" to "${UnitMath.format(idIn, decimals)} ${unit.code}",
                    "Outer Ø" to "${UnitMath.format(UnitMath.fromMm(od, unit), decimals)} ${unit.code}",
                    "Thickness / Pitch" to "${UnitMath.format(tIn, decimals)} ${unit.code}",
                    "Turns" to UnitMath.format(turns, 2)
                ),
                results = listOf(
                    ResultItem("Total Strip Length", "پٹی کی کل لمبائی", UnitMath.format(totalLenMm / 1000.0, 3), "m", isPrimary = true),
                    ResultItem("Length in ${unit.code}", "لمبائی (${unit.code})", UnitMath.format(UnitMath.fromMm(totalLenMm, unit), decimals), unit.code),
                    ResultItem("Number of Turns", "چکروں کی تعداد", UnitMath.format(turns, 2), "turns", isPrimary = true),
                    ResultItem("Outer Diameter", "بیرونی قطر", UnitMath.format(UnitMath.fromMm(od, unit), decimals), unit.code),
                    ResultItem("Approx. Coil Weight", "تخمینی وزن", UnitMath.format(weightKg, 2), "kg", isExact = false),
                    ResultItem("Strip Surface Area", "پٹی کا رقبہ", UnitMath.format(stripAreaM2, 3), "m²")
                ),
                steps = listOf(
                    CalcStep(
                        if (isCylindrical) "Helical Turn Length" else "Spiral Length",
                        "لمبائی",
                        if (isCylindrical) "L = N × √((π·D)² + p²)" else "L = π·(OD² - ID²) / (4·t)",
                        "ID=${UnitMath.format(id, 1)}, OD=${UnitMath.format(od, 1)}, t=${UnitMath.format(t, 2)}",
                        "${UnitMath.format(totalLenMm / 1000.0, 3)} m"
                    )
                ),
                drawingSpec = DrawingSpec.SpiralCoilDrawing(id, od, t, turns, totalLenMm, isCylindrical, unit)
            )
        )
    }
}
