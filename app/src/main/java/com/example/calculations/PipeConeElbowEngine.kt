package com.example.calculations

import com.example.model.*
import kotlin.math.*

object PipeConeElbowEngine {

    fun calculatePipe(
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val odIn = UnitMath.parsePositive(inputs["od"])
            ?: return CalcOutput.Error("Enter a valid positive pipe outside diameter.", "صحیح پائپ آؤٹ سائیڈ قطر درج کریں۔")
        val wallIn = UnitMath.parsePositive(inputs["wall"])
            ?: return CalcOutput.Error("Enter a valid positive wall thickness.", "صحیح وال تھکنس درج کریں۔")
        val lenIn = UnitMath.parsePositive(inputs["length"])
            ?: return CalcOutput.Error("Enter a valid positive pipe length.", "صحیح پائپ لمبائی درج کریں۔")
        val divisions = (UnitMath.parseDouble(inputs["divisions"])?.toInt() ?: 12).coerceIn(4, 36)

        val od = UnitMath.toMm(odIn, unit)
        val wall = UnitMath.toMm(wallIn, unit)
        val length = UnitMath.toMm(lenIn, unit)

        if (wall * 2.0 >= od) {
            return CalcOutput.Error(
                "Wall thickness (2×t) must be less than pipe OD.",
                "وال تھکنس (2×t) پائپ کے قطر سے کم ہونی چاہیے۔"
            )
        }

        val branchOdMm = if (mode == "intersection" || mode == "miter") {
            val bVal = UnitMath.parsePositive(inputs["branch_od"])
                ?: return CalcOutput.Error("Enter a valid branch / mating pipe OD.", "صحیح برانچ پائپ قطر درج کریں۔")
            UnitMath.toMm(bVal, unit)
        } else 0.0

        val angleDeg = if (mode == "intersection" || mode == "miter") {
            val a = UnitMath.parsePositive(inputs["angle"]) ?: 90.0
            if (a <= 5.0 || a > 175.0) {
                return CalcOutput.Error("Cut/branch angle must be between 5° and 175°.", "کٹ یا برانچ زاویہ 5° اور 175° کے درمیان ہونا چاہیے۔")
            }
            a
        } else 90.0

        if (mode == "intersection" && branchOdMm > od) {
            return CalcOutput.Error(
                "Branch pipe OD cannot exceed main pipe OD for standard saddle intersection.",
                "برانچ پائپ کا قطر مین پائپ کے قطر سے زیادہ نہیں ہو سکتا۔"
            )
        }

        val id = od - 2.0 * wall
        val meanD = od - wall
        val circ = PI * od
        val idCirc = PI * id
        val outerAreaM2 = (PI * od * length) * 1e-6
        val innerVolM3 = (PI / 4.0 * id.pow(2) * length) * 1e-9
        val internalLitres = innerVolM3 * 1000.0
        val steelAreaMm2 = PI / 4.0 * (od.pow(2) - id.pow(2))
        val weightKg = steelAreaMm2 * length * 1e-9 * densityKgM3

        val angleRad = UnitMath.degToRad(angleDeg)
        val cutCurve = mutableListOf<Point2D>()
        val tableRows = mutableListOf<CoordinateRow>()

        val effectiveDia = if (mode == "intersection") branchOdMm else od
        val maxCutbackMm: Double = when (mode) {
            "miter" -> {
                val miterRad = UnitMath.degToRad((180.0 - angleDeg) / 2.0).coerceIn(0.01, 1.52)
                (od / 2.0) * tan(miterRad) * 2.0
            }
            "intersection" -> {
                val r = branchOdMm / 2.0
                val R = od / 2.0
                var maxY = 0.0
                for (i in 0..divisions) {
                    val theta = 2.0 * PI * i / divisions
                    val y = (R - sqrt((R * R - (r * sin(theta)).pow(2)).coerceAtLeast(0.0))) / sin(angleRad) +
                        (r * cos(theta)) / tan(angleRad)
                    if (abs(y) > maxY) maxY = abs(y)
                }
                maxY
            }
            else -> 0.0
        }

        val devCirc = PI * effectiveDia
        for (i in 0..divisions) {
            val deg = 360.0 * i / divisions
            val theta = UnitMath.degToRad(deg)
            val xMm = devCirc * i / divisions
            val yMm = when (mode) {
                "miter" -> {
                    val miterRad = UnitMath.degToRad((180.0 - angleDeg) / 2.0).coerceIn(0.01, 1.52)
                    (od / 2.0) * (1.0 - cos(theta)) * tan(miterRad)
                }
                "intersection" -> {
                    val r = branchOdMm / 2.0
                    val R = od / 2.0
                    val saddle = (R - sqrt((R * R - (r * sin(theta)).pow(2)).coerceAtLeast(0.0))) / sin(angleRad)
                    val slantOffset = (r * (1.0 - cos(theta))) / tan(angleRad)
                    saddle + slantOffset
                }
                else -> 0.0
            }
            cutCurve.add(Point2D(xMm, yMm))
            tableRows.add(
                CoordinateRow(
                    "${deg.roundToInt()}°",
                    UnitMath.format(UnitMath.fromMm(xMm, unit), decimals),
                    UnitMath.format(UnitMath.fromMm(yMm, unit), decimals),
                    UnitMath.format(UnitMath.fromMm(length - yMm, unit), decimals)
                )
            )
        }

        val results = buildList {
            add(ResultItem("Outside Circumference", "بیرونی محیط", UnitMath.format(UnitMath.fromMm(circ, unit), decimals), unit.code, isPrimary = true))
            add(ResultItem("Inside Diameter (ID)", "اندرونی قطر (ID)", UnitMath.format(UnitMath.fromMm(id, unit), decimals), unit.code))
            add(ResultItem("Mean Diameter", "اوسط قطر", UnitMath.format(UnitMath.fromMm(meanD, unit), decimals), unit.code))
            add(ResultItem("Pipe Weight", "پائپ کا وزن", UnitMath.format(weightKg, decimals), "kg", isPrimary = true, isExact = false))
            add(ResultItem("External Surface Area", "بیرونی سطحی رقبہ", UnitMath.format(outerAreaM2, decimals.coerceAtLeast(3)), "m²"))
            add(ResultItem("Internal Capacity", "اندرونی گنجائش", UnitMath.format(internalLitres, decimals), "L"))
            add(ResultItem("Internal Volume", "اندرونی حجم", UnitMath.formatSmart(innerVolM3, 4), "m³"))
            add(ResultItem("Cross-Section Area", "کراس سیکشن رقبہ", UnitMath.format(steelAreaMm2, 1), "mm²"))
            add(ResultItem("Inside Circumference", "اندرونی محیط", UnitMath.format(UnitMath.fromMm(idCirc, unit), decimals), unit.code))
            if (mode == "miter" || mode == "intersection") {
                add(ResultItem("Max Cut Ordinate", "زیادہ سے زیادہ کٹ اونچائی", UnitMath.format(UnitMath.fromMm(maxCutbackMm, unit), decimals), unit.code, isPrimary = true))
            }
        }

        val steps = listOf(
            CalcStep("Circumference", "محیط", "C = π × OD", "π × ${UnitMath.format(od, 2)} mm", "${UnitMath.format(circ, 2)} mm"),
            CalcStep("Inside Diameter", "اندرونی قطر", "ID = OD - 2t", "${UnitMath.format(od, 2)} - 2(${UnitMath.format(wall, 2)})", "${UnitMath.format(id, 2)} mm"),
            CalcStep("External Surface Area", "بیرونی سطحی رقبہ", "A = π × OD × L / 10⁶", "π × ${UnitMath.format(od, 1)} × ${UnitMath.format(length, 1)} / 10⁶", "${UnitMath.format(outerAreaM2, 4)} m²"),
            CalcStep("Steel Mass", "اسٹیل وزن", "W = (π/4)(OD² - ID²) × L × ρ × 10⁻⁹", "A_s × ${UnitMath.format(length, 1)} × ${UnitMath.format(densityKgM3, 0)} × 10⁻⁹", "${UnitMath.format(weightKg, 2)} kg")
        )

        val modeTitle = when (mode) {
            "miter" -> "Pipe Miter Cut Layout" to "پائپ مائٹر کٹ لے آؤٹ"
            "intersection" -> "Pipe-to-Pipe Branch Intersection" to "پائپ ٹو پائپ برانچ انٹر سیکشن"
            else -> "Straight Pipe Fabrication" to "سیدھا پائپ فیبریکیشن"
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.PIPE,
                titleEn = "Pipe Fabrication Calculator",
                titleUr = "پائپ فیبریکیشن کیلکولیٹر",
                modeLabelEn = modeTitle.first,
                modeLabelUr = modeTitle.second,
                isExactOverall = false,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "OD" to "${UnitMath.format(odIn, decimals)} ${unit.code}",
                    "Wall (t)" to "${UnitMath.format(wallIn, decimals)} ${unit.code}",
                    "Length (L)" to "${UnitMath.format(lenIn, decimals)} ${unit.code}"
                ) + if (branchOdMm > 0) listOf(
                    "Branch OD" to "${UnitMath.format(UnitMath.fromMm(branchOdMm, unit), decimals)} ${unit.code}",
                    "Angle" to "${UnitMath.format(angleDeg, 1)}°"
                ) else emptyList(),
                results = results,
                steps = steps,
                drawingSpec = DrawingSpec.PipeLayout(od, id, length, branchOdMm, angleDeg, cutCurve, unit),
                coordinateTable = if (mode != "straight") CoordinateTable(
                    "2D Cutting Ordinates (${unit.code})",
                    "2D کٹنگ کوآرڈینیٹس (${unit.code})",
                    "Arc X",
                    "Cut Y",
                    "Rem L",
                    tableRows
                ) else null,
                notesEn = "Theoretical weight uses nominal wall thickness & density. Add weld gap / trim allowance on site.",
                notesUr = "وزن نومنل تھکنس اور کثافت کی بنیاد پر ہے۔ سائٹ پر ویلڈ گیپ / ٹرم الاؤنس شامل کریں۔"
            )
        )
    }

    fun calculateConeOrFrustum(
        calculatorId: CalculatorId,
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val isFrustumOnly = calculatorId == CalculatorId.FRUSTUM
        val dLargeIn = UnitMath.parsePositive(inputs["d_large"])
            ?: return CalcOutput.Error("Enter a valid positive large diameter.", "صحیح بڑا قطر درج کریں۔")
        val dSmallIn = if (isFrustumOnly) {
            UnitMath.parsePositive(inputs["d_small"])
                ?: return CalcOutput.Error("Enter a valid positive top/small diameter.", "صحیح چھوٹا قطر درج کریں۔")
        } else {
            val raw = inputs["d_small"]?.trim().orEmpty()
            if (raw.isEmpty()) 0.0 else UnitMath.parseNonNegative(raw)
                ?: return CalcOutput.Error("Small diameter must be zero or positive.", "چھوٹا قطر صفر یا مثبت ہونا چاہیے۔")
        }
        val heightIn = UnitMath.parsePositive(inputs["height"])
            ?: return CalcOutput.Error("Enter a valid positive vertical height.", "صحیح عمودی اونچائی درج کریں۔")
        val thickIn = UnitMath.parseNonNegative(inputs["thickness"]) ?: 0.0
        val divisions = (UnitMath.parseDouble(inputs["divisions"])?.toInt() ?: 12).coerceIn(4, 36)
        val eccentricityIn = if (mode == "eccentric") UnitMath.parseNonNegative(inputs["eccentricity"]) ?: 0.0 else 0.0

        val D = UnitMath.toMm(dLargeIn, unit)
        val d = UnitMath.toMm(dSmallIn, unit)
        val H = UnitMath.toMm(heightIn, unit)
        val t = UnitMath.toMm(thickIn, unit)
        val e = UnitMath.toMm(eccentricityIn, unit)

        if (d >= D) {
            return CalcOutput.Error(
                "Large diameter (D) must be greater than small diameter (d).",
                "بڑا قطر (D) چھوٹے قطر (d) سے بڑا ہونا چاہیے۔"
            )
        }
        if (t >= (D - d) * 0.5 && mode != "eccentric" && t > D * 0.25) {
            return CalcOutput.Error(
                "Plate thickness is unusually large compared to cone diameters.",
                "پلیٹ کی موٹائی کون کے قطر کے مقابلے میں بہت زیادہ ہے۔"
            )
        }

        // Mean diameter adjustment when thickness is given (neutral axis center)
        val Dm = (D - t).coerceAtLeast(1.0)
        val dm = if (d > 0.0) (d - t).coerceAtLeast(0.0) else 0.0
        val R = Dm / 2.0
        val r = dm / 2.0
        val diffR = R - r

        // Exact concentric slant height & flat pattern sector
        val slantH = sqrt(H * H + diffR * diffR)
        val devOuterR = if (diffR > 1e-6) R * slantH / diffR else slantH
        val devInnerR = if (r > 0.0 && diffR > 1e-6) r * slantH / diffR else 0.0
        val sectorAngleDeg = (180.0 * Dm) / devOuterR
        val outerArcLen = PI * Dm
        val innerArcLen = PI * dm
        val chordLen = 2.0 * devOuterR * sin(UnitMath.degToRad(sectorAngleDeg.coerceAtMost(359.99) / 2.0))
        val surfaceAreaM2 = PI * (R + r) * slantH * 1e-6
        val volumeM3 = (PI * H / 3.0) * (R * R + R * r + r * r) * 1e-9
        val weightKg = surfaceAreaM2 * (t / 1000.0) * densityKgM3

        // Eccentric cone triangulation slant lengths around circumference
        val eccRows = mutableListOf<CoordinateRow>()
        val eccSlants = mutableListOf<Double>()
        if (mode == "eccentric") {
            val halfDiv = divisions / 2
            for (i in 0..halfDiv) {
                val theta = PI * i / halfDiv
                val dx = (R - r) * cos(theta) + e
                val dy = (R - r) * sin(theta)
                val trueLen = sqrt(dx * dx + dy * dy + H * H)
                eccSlants.add(trueLen)
                eccRows.add(
                    CoordinateRow(
                        "${(i * 180.0 / halfDiv).roundToInt()}°",
                        UnitMath.format(UnitMath.fromMm(trueLen, unit), decimals),
                        UnitMath.format(UnitMath.fromMm(outerArcLen * i / divisions, unit), decimals),
                        UnitMath.format(UnitMath.fromMm(innerArcLen * i / divisions, unit), decimals)
                    )
                )
            }
        } else {
            // Radial division coordinates (X, Y) from apex center
            for (i in 0..divisions) {
                val angDeg = -sectorAngleDeg / 2.0 + sectorAngleDeg * i / divisions
                val rad = UnitMath.degToRad(angDeg)
                val ox = devOuterR * cos(rad)
                val oy = devOuterR * sin(rad)
                eccRows.add(
                    CoordinateRow(
                        "P$i",
                        "${UnitMath.format(angDeg, 1)}°",
                        UnitMath.format(UnitMath.fromMm(ox, unit), decimals),
                        UnitMath.format(UnitMath.fromMm(oy, unit), decimals)
                    )
                )
            }
        }

        val halfConeAngle = UnitMath.radToDeg(atan2(diffR, H))
        val results = buildList {
            add(ResultItem("Slant Height (L)", "ترچھی اونچائی (L)", UnitMath.format(UnitMath.fromMm(slantH, unit), decimals), unit.code, isPrimary = true))
            add(ResultItem("Outer Dev Radius (R₁)", "بیرونی ڈیولپمنٹ رداس", UnitMath.format(UnitMath.fromMm(devOuterR, unit), decimals), unit.code, isPrimary = true))
            if (devInnerR > 0.0) {
                add(ResultItem("Inner Dev Radius (R₂)", "اندرونی ڈیولپمنٹ رداس", UnitMath.format(UnitMath.fromMm(devInnerR, unit), decimals), unit.code))
            }
            add(ResultItem("Sector Angle (θ)", "سیکٹر زاویہ (θ)", UnitMath.format(sectorAngleDeg, 2), "°", isPrimary = true))
            add(ResultItem("Outer Arc Length", "بیرونی آرک لمبائی", UnitMath.format(UnitMath.fromMm(outerArcLen, unit), decimals), unit.code))
            if (innerArcLen > 0.0) {
                add(ResultItem("Inner Arc Length", "اندرونی آرک لمبائی", UnitMath.format(UnitMath.fromMm(innerArcLen, unit), decimals), unit.code))
            }
            add(ResultItem("Outer Chord Width", "بیرونی کورڈ چوڑائی", UnitMath.format(UnitMath.fromMm(chordLen, unit), decimals), unit.code))
            add(ResultItem("Half Apex Angle (α)", "نصف زاویہ (α)", UnitMath.format(halfConeAngle, 2), "°"))
            add(ResultItem("Surface Area", "سطحی رقبہ", UnitMath.format(surfaceAreaM2, 4), "m²"))
            add(ResultItem("Internal Volume", "اندرونی حجم", UnitMath.format(volumeM3 * 1000.0, decimals), "L"))
            if (t > 0.0) {
                add(ResultItem("Est. Plate Weight", "تخمینی پلیٹ وزن", UnitMath.format(weightKg, decimals), "kg", isExact = false))
            }
            if (mode == "eccentric" && eccSlants.isNotEmpty()) {
                add(ResultItem("Min / Max True Slant", "کم / زیادہ ترچھی لمبائی", "${UnitMath.format(UnitMath.fromMm(eccSlants.min(), unit), 1)} / ${UnitMath.format(UnitMath.fromMm(eccSlants.max(), unit), 1)}", unit.code, isExact = false))
            }
        }

        val steps = listOf(
            CalcStep("Mean Diameters", "اوسط قطر", "Dm = D - t, dm = d - t", "${UnitMath.format(D, 1)} - ${UnitMath.format(t, 1)}", "Dm = ${UnitMath.format(Dm, 1)} mm"),
            CalcStep("Slant Height", "ترچھی اونچائی", "L = √(H² + (R - r)²)", "√(${UnitMath.format(H, 1)}² + ${UnitMath.format(diffR, 1)}²)", "${UnitMath.format(slantH, 2)} mm"),
            CalcStep("Outer Dev Radius", "بیرونی رداس", "R₁ = R × L / (R - r)", "${UnitMath.format(R, 1)} × ${UnitMath.format(slantH, 1)} / ${UnitMath.format(diffR, 1)}", "${UnitMath.format(devOuterR, 2)} mm"),
            CalcStep("Sector Angle", "سیکٹر زاویہ", "θ = (180 × Dm) / R₁", "(180 × ${UnitMath.format(Dm, 1)}) / ${UnitMath.format(devOuterR, 1)}", "${UnitMath.format(sectorAngleDeg, 2)}°")
        )

        val modeLabels = when {
            isFrustumOnly -> "Truncated Frustum" to "کٹے ہوئے کون کا فرسٹم"
            mode == "eccentric" -> "Eccentric Cone (Triangulation)" to "غیر مرکزی کون (ٹرائی اینگولیشن)"
            mode == "full" -> "Full Concentric Cone" to "مکمل مرکزی کون"
            else -> "Concentric Cone" to "مرکزی کون"
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = calculatorId,
                titleEn = if (isFrustumOnly) "Frustum Development Calculator" else "Cone Development Calculator",
                titleUr = if (isFrustumOnly) "فرسٹم ڈیولپمنٹ کیلکولیٹر" else "کون ڈیولپمنٹ کیلکولیٹر",
                modeLabelEn = modeLabels.first,
                modeLabelUr = modeLabels.second,
                isExactOverall = mode != "eccentric" && t == 0.0,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "D (Bottom)" to "${UnitMath.format(dLargeIn, decimals)} ${unit.code}",
                    "d (Top)" to "${UnitMath.format(dSmallIn, decimals)} ${unit.code}",
                    "Height (H)" to "${UnitMath.format(heightIn, decimals)} ${unit.code}",
                    "Thickness (t)" to "${UnitMath.format(thickIn, decimals)} ${unit.code}",
                    "Divisions" to "$divisions"
                ) + if (mode == "eccentric") listOf("Offset (e)" to "${UnitMath.format(eccentricityIn, decimals)} ${unit.code}") else emptyList(),
                results = results,
                steps = steps,
                drawingSpec = DrawingSpec.ConeFlatPattern(
                    outerRadiusMm = devOuterR,
                    innerRadiusMm = devInnerR,
                    sectorAngleDeg = sectorAngleDeg,
                    largeDiaMm = Dm,
                    smallDiaMm = dm,
                    heightMm = H,
                    divisions = divisions,
                    isEccentric = mode == "eccentric",
                    eccentricSlantLengths = eccSlants,
                    unit = unit
                ),
                coordinateTable = if (mode == "eccentric") {
                    CoordinateTable("True Slant Lengths (${unit.code})", "حقیقی ترچھی لمبائیاں (${unit.code})", "Slant L", "Base Arc", "Top Arc", eccRows)
                } else {
                    CoordinateTable("Outer Arc Coordinates (${unit.code})", "بیرونی آرک کوآرڈینیٹس (${unit.code})", "Angle", "X", "Y", eccRows)
                },
                notesEn = if (t > 0) "Adjusted to neutral mean diameter (D - t) for rolling." else "Pure geometric neutral surface development.",
                notesUr = if (t > 0) "رولنگ کے لیے اوسط قطر (D - t) استعمال کیا گیا ہے۔" else "خالص جیومیٹریکل سطحی ڈیولپمنٹ۔"
            )
        )
    }

    fun calculateElbowOrBend(
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        if (mode == "sheet_bend") {
            val legAIn = UnitMath.parsePositive(inputs["leg_a"]) ?: 100.0
            val legBIn = UnitMath.parsePositive(inputs["leg_b"]) ?: 80.0
            val rIn = UnitMath.parseNonNegative(inputs["radius"])
                ?: return CalcOutput.Error("Enter a valid inside bend radius.", "صحیح اندرونی بینڈ رداس درج کریں۔")
            val tIn = UnitMath.parsePositive(inputs["thickness"])
                ?: return CalcOutput.Error("Enter a valid sheet thickness.", "صحیح شیٹ تھکنس درج کریں۔")
            val angleDeg = UnitMath.parsePositive(inputs["angle"]) ?: 90.0
            val kFactor = (UnitMath.parseDouble(inputs["k_factor"]) ?: material.defaultKFactor).coerceIn(0.05, 0.95)

            if (angleDeg > 179.0) {
                return CalcOutput.Error("Bend angle must be less than 179°.", "بینڈ زاویہ 179° سے کم ہونا چاہیے۔")
            }

            val legA = UnitMath.toMm(legAIn, unit)
            val legB = UnitMath.toMm(legBIn, unit)
            val ir = UnitMath.toMm(rIn, unit)
            val t = UnitMath.toMm(tIn, unit)
            val rad = UnitMath.degToRad(angleDeg)
            val bendAllowance = rad * (ir + kFactor * t)
            val ossb = tan(rad / 2.0) * (ir + t)
            val bendDeduction = 2.0 * ossb - bendAllowance
            val flatLen = legA + legB - bendDeduction

            return CalcOutput.Success(
                CalcSuccess(
                    calculatorId = CalculatorId.ELBOW,
                    titleEn = "Elbow & Bend Calculator",
                    titleUr = "ایلبو اور بینڈ کیلکولیٹر",
                    modeLabelEn = "Sheet Metal Bend Allowance",
                    modeLabelUr = "شیٹ میٹل بینڈ الاؤنس",
                    isExactOverall = false,
                    unit = unit,
                    materialLabel = material.nameEn,
                    densityKgM3 = densityKgM3,
                    inputSummary = listOf(
                        "Flange A" to "${UnitMath.format(legAIn, decimals)} ${unit.code}",
                        "Flange B" to "${UnitMath.format(legBIn, decimals)} ${unit.code}",
                        "Inside R" to "${UnitMath.format(rIn, decimals)} ${unit.code}",
                        "Thickness" to "${UnitMath.format(tIn, decimals)} ${unit.code}",
                        "Angle" to "${UnitMath.format(angleDeg, 1)}°",
                        "K-Factor" to UnitMath.format(kFactor, 3)
                    ),
                    results = listOf(
                        ResultItem("Flat Blank Length", "فلیٹ بلینک لمبائی", UnitMath.format(UnitMath.fromMm(flatLen, unit), decimals), unit.code, isPrimary = true, isExact = false),
                        ResultItem("Bend Allowance (BA)", "بینڈ الاؤنس (BA)", UnitMath.format(UnitMath.fromMm(bendAllowance, unit), decimals), unit.code, isPrimary = true),
                        ResultItem("Bend Deduction (BD)", "بینڈ ڈیڈکشن (BD)", UnitMath.format(UnitMath.fromMm(bendDeduction, unit), decimals), unit.code, isPrimary = true),
                        ResultItem("Outside Setback (OSSB)", "آؤٹ سائیڈ سیٹ بیک", UnitMath.format(UnitMath.fromMm(ossb, unit), decimals), unit.code),
                        ResultItem("Neutral Axis Offset", "نیوٹرل ایکسس آفسیٹ", UnitMath.format(UnitMath.fromMm(kFactor * t, unit), decimals), unit.code)
                    ),
                    steps = listOf(
                        CalcStep("Bend Allowance", "بینڈ الاؤنس", "BA = (θ·π/180) × (R + K·t)", "${UnitMath.format(rad, 4)} × (${UnitMath.format(ir, 2)} + ${UnitMath.format(kFactor * t, 2)})", "${UnitMath.format(bendAllowance, 3)} mm"),
                        CalcStep("Outside Setback", "سیٹ بیک", "OSSB = tan(θ/2) × (R + t)", "tan(${UnitMath.format(angleDeg / 2, 1)}°) × ${UnitMath.format(ir + t, 2)}", "${UnitMath.format(ossb, 3)} mm"),
                        CalcStep("Bend Deduction", "بینڈ ڈیڈکشن", "BD = 2×OSSB - BA", "2(${UnitMath.format(ossb, 2)}) - ${UnitMath.format(bendAllowance, 2)}", "${UnitMath.format(bendDeduction, 3)} mm"),
                        CalcStep("Flat Length", "فلیٹ لمبائی", "L = A + B - BD", "${UnitMath.format(legA, 1)} + ${UnitMath.format(legB, 1)} - ${UnitMath.format(bendDeduction, 2)}", "${UnitMath.format(flatLen, 2)} mm")
                    ),
                    drawingSpec = DrawingSpec.ElbowMiter(
                        odMm = t, clrMm = ir, totalAngleDeg = angleDeg, segments = 1,
                        cutAngleDeg = angleDeg / 2.0, isSheetBend = true, bendLengthMm = flatLen,
                        bendAllowanceMm = bendAllowance, unit = unit
                    ),
                    notesEn = "Verify K-factor against your press brake tooling and material batch.",
                    notesUr = "اپنی پریس بریک ڈائی کے مطابق K-فیکٹر کی تصدیق کریں۔"
                )
            )
        }

        // Segmented / Mitered elbow (45°, 90°, custom)
        val odIn = UnitMath.parsePositive(inputs["od"])
            ?: return CalcOutput.Error("Enter a valid pipe diameter.", "صحیح پائپ قطر درج کریں۔")
        val clrIn = UnitMath.parsePositive(inputs["radius"])
            ?: return CalcOutput.Error("Enter a valid centerline bend radius.", "صحیح سینٹر لائن رداس درج کریں۔")
        val angleDeg = when (mode) {
            "elbow_45" -> 45.0
            "elbow_90" -> 90.0
            else -> UnitMath.parsePositive(inputs["angle"]) ?: 90.0
        }
        val segments = (UnitMath.parseDouble(inputs["segments"])?.toInt() ?: 4).coerceIn(2, 16)
        val tIn = UnitMath.parseNonNegative(inputs["thickness"]) ?: 0.0

        val od = UnitMath.toMm(odIn, unit)
        val clr = UnitMath.toMm(clrIn, unit)
        val t = UnitMath.toMm(tIn, unit)

        if (clr <= od / 2.0) {
            return CalcOutput.Error(
                "Centerline radius (CLR) must be greater than pipe radius (OD/2).",
                "سینٹر لائن رداس پائپ کے رداس (OD/2) سے بڑا ہونا چاہیے۔"
            )
        }
        if (angleDeg <= 1.0 || angleDeg > 180.0) {
            return CalcOutput.Error("Elbow angle must be between 1° and 180°.", "ایلبو زاویہ 1° اور 180° کے درمیان ہونا چاہیے۔")
        }

        val cutAngleDeg = angleDeg / (2.0 * (segments - 1))
        val cutRad = UnitMath.degToRad(cutAngleDeg)
        val endBack = (clr - od / 2.0) * tan(cutRad)
        val endThroat = (clr - od / 2.0) * tan(cutRad)
        val endCenter = clr * tan(cutRad)
        val endOuter = (clr + od / 2.0) * tan(cutRad)

        val midCenter = 2.0 * endCenter
        val midBack = 2.0 * endOuter
        val midThroat = 2.0 * endThroat
        val totalCenterArc = clr * UnitMath.degToRad(angleDeg)
        val totalFlatLen = segments.let { seg -> 2 * endCenter + (seg - 2) * midCenter }
        val devWidth = PI * od
        val surfaceAreaM2 = devWidth * totalCenterArc * 1e-6
        val weightKg = if (t > 0) surfaceAreaM2 * (t / 1000.0) * densityKgM3 else 0.0

        val rows = (0..12).map { i ->
            val deg = i * 30.0
            val theta = UnitMath.degToRad(deg)
            val yEnd = (clr + (od / 2.0) * cos(theta)) * tan(cutRad)
            val yMid = 2.0 * yEnd
            CoordinateRow(
                "${deg.roundToInt()}°",
                UnitMath.format(UnitMath.fromMm(devWidth * i / 12.0, unit), decimals),
                UnitMath.format(UnitMath.fromMm(yEnd, unit), decimals),
                UnitMath.format(UnitMath.fromMm(yMid, unit), decimals)
            )
        }

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.ELBOW,
                titleEn = "Elbow & Bend Calculator",
                titleUr = "ایلبو اور بینڈ کیلکولیٹر",
                modeLabelEn = "$segments-Segment ${UnitMath.format(angleDeg, 0)}° Miter Elbow",
                modeLabelUr = "$segments-سیگمنٹ ${UnitMath.format(angleDeg, 0)}° مائٹر ایلبو",
                isExactOverall = true,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Pipe OD" to "${UnitMath.format(odIn, decimals)} ${unit.code}",
                    "CLR" to "${UnitMath.format(clrIn, decimals)} ${unit.code}",
                    "Angle" to "${UnitMath.format(angleDeg, 1)}°",
                    "Segments" to "$segments"
                ),
                results = buildList {
                    add(ResultItem("Miter Cut Angle (β)", "مائٹر کٹ زاویہ (β)", UnitMath.format(cutAngleDeg, 2), "°", isPrimary = true))
                    add(ResultItem("End Piece Heel (Outer)", "اینڈ پیس ہیل (بیرونی)", UnitMath.format(UnitMath.fromMm(endOuter, unit), decimals), unit.code, isPrimary = true))
                    add(ResultItem("End Piece Throat (Inner)", "اینڈ پیس تھروٹ (اندرونی)", UnitMath.format(UnitMath.fromMm(endThroat, unit), decimals), unit.code))
                    add(ResultItem("End Piece Centerline", "اینڈ پیس سینٹر", UnitMath.format(UnitMath.fromMm(endCenter, unit), decimals), unit.code))
                    add(ResultItem("Middle Piece Heel", "مڈل پیس ہیل", UnitMath.format(UnitMath.fromMm(midBack, unit), decimals), unit.code))
                    add(ResultItem("Middle Piece Throat", "مڈل پیس تھروٹ", UnitMath.format(UnitMath.fromMm(midThroat, unit), decimals), unit.code))
                    add(ResultItem("Centerline Arc Length", "سینٹر لائن آرک لمبائی", UnitMath.format(UnitMath.fromMm(totalCenterArc, unit), decimals), unit.code))
                    add(ResultItem("Mitered Total Length", "کل مائٹر لمبائی", UnitMath.format(UnitMath.fromMm(totalFlatLen, unit), decimals), unit.code))
                    add(ResultItem("Flat Pattern Width (π·OD)", "فلیٹ چوڑائی", UnitMath.format(UnitMath.fromMm(devWidth, unit), decimals), unit.code))
                    add(ResultItem("Surface Area", "سطحی رقبہ", UnitMath.format(surfaceAreaM2, 4), "m²"))
                    if (t > 0) add(ResultItem("Approx. Weight", "تخمینی وزن", UnitMath.format(weightKg, decimals), "kg", isExact = false))
                },
                steps = listOf(
                    CalcStep("Miter Angle", "مائٹر زاویہ", "β = θ / (2 × (N - 1))", "${UnitMath.format(angleDeg, 1)} / (2 × ${segments - 1})", "${UnitMath.format(cutAngleDeg, 2)}°"),
                    CalcStep("End Heel", "اینڈ ہیل", "H_end = (CLR + OD/2) × tan(β)", "(${UnitMath.format(clr, 1)} + ${UnitMath.format(od / 2, 1)}) × tan(${UnitMath.format(cutAngleDeg, 2)}°)", "${UnitMath.format(endOuter, 2)} mm"),
                    CalcStep("End Throat", "اینڈ تھروٹ", "T_end = (CLR - OD/2) × tan(β)", "(${UnitMath.format(clr, 1)} - ${UnitMath.format(od / 2, 1)}) × tan(${UnitMath.format(cutAngleDeg, 2)}°)", "${UnitMath.format(endThroat, 2)} mm"),
                    CalcStep("Middle Piece", "مڈل پیس", "Mid = 2 × End Piece", "2 × ${UnitMath.format(endOuter, 2)}", "${UnitMath.format(midBack, 2)} mm")
                ),
                drawingSpec = DrawingSpec.ElbowMiter(
                    odMm = od, clrMm = clr, totalAngleDeg = angleDeg, segments = segments,
                    cutAngleDeg = cutAngleDeg, isSheetBend = false, bendLengthMm = totalCenterArc,
                    bendAllowanceMm = 0.0, unit = unit
                ),
                coordinateTable = CoordinateTable(
                    "Segment Development (${unit.code})",
                    "سیگمنٹ ڈیولپمنٹ (${unit.code})",
                    "Arc X", "End Y", "Mid Y", rows
                )
            )
        )
    }

    fun calculateTee(
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        densityKgM3: Double,
        decimals: Int
    ): CalcOutput {
        val mainOdIn = UnitMath.parsePositive(inputs["main_od"])
            ?: return CalcOutput.Error("Enter a valid main header pipe OD.", "صحیح مین پائپ قطر درج کریں۔")
        val branchOdIn = if (mode == "equal") mainOdIn else UnitMath.parsePositive(inputs["branch_od"])
            ?: return CalcOutput.Error("Enter a valid branch pipe OD.", "صحیح برانچ پائپ قطر درج کریں۔")
        val angleDeg = if (mode == "angled") {
            val a = UnitMath.parsePositive(inputs["angle"]) ?: 45.0
            if (a < 15.0 || a > 165.0) return CalcOutput.Error("Branch angle must be between 15° and 165°.", "برانچ زاویہ 15° اور 165° کے درمیان ہونا چاہیے۔")
            a
        } else 90.0
        val divisions = (UnitMath.parseDouble(inputs["divisions"])?.toInt() ?: 12).coerceIn(8, 36)
        val mainLenIn = UnitMath.parsePositive(inputs["branch_len"]) ?: (branchOdIn * 1.5)

        val D = UnitMath.toMm(mainOdIn, unit)
        val d = UnitMath.toMm(branchOdIn, unit)
        val branchLen = UnitMath.toMm(mainLenIn, unit)
        if (d > D) {
            return CalcOutput.Error("Branch OD cannot exceed main pipe OD.", "برانچ پائپ کا قطر مین پائپ سے بڑا نہیں ہو سکتا۔")
        }

        val R = D / 2.0
        val r = d / 2.0
        val sinA = sin(UnitMath.degToRad(angleDeg))
        val tanA = tan(UnitMath.degToRad(angleDeg))
        val circ = PI * d

        val coords = mutableListOf<Point2D>()
        val rows = mutableListOf<CoordinateRow>()
        var maxRise = 0.0
        for (i in 0..divisions) {
            val deg = 360.0 * i / divisions
            val theta = UnitMath.degToRad(deg)
            val x = circ * i / divisions
            val saddle = (R - sqrt((R * R - (r * sin(theta)).pow(2)).coerceAtLeast(0.0))) / sinA
            val lateral = if (abs(angleDeg - 90.0) < 0.01) 0.0 else (r * (1.0 - cos(theta))) / tanA
            val y = saddle + lateral
            if (y > maxRise) maxRise = y
            coords.add(Point2D(x, y))
            rows.add(
                CoordinateRow(
                    "${deg.roundToInt()}°",
                    UnitMath.format(UnitMath.fromMm(x, unit), decimals),
                    UnitMath.format(UnitMath.fromMm(y, unit), decimals),
                    UnitMath.format(UnitMath.fromMm(branchLen + y, unit), decimals)
                )
            )
        }

        val holeMajor = d / sinA
        val holeMinor = 2.0 * R * asin((r / R).coerceIn(0.0, 1.0))

        return CalcOutput.Success(
            CalcSuccess(
                calculatorId = CalculatorId.TEE,
                titleEn = "Tee Development Calculator",
                titleUr = "ٹی ڈیولپمنٹ کیلکولیٹر",
                modeLabelEn = when (mode) {
                    "equal" -> "Equal Tee (90°)"
                    "angled" -> "Angled Branch Tee (${UnitMath.format(angleDeg, 0)}°)"
                    else -> "Unequal Tee (90°)"
                },
                modeLabelUr = when (mode) {
                    "equal" -> "برابر ٹی (90°)"
                    "angled" -> "زاویہ دار برانچ ٹی (${UnitMath.format(angleDeg, 0)}°)"
                    else -> "غیر برابر ٹی (90°)"
                },
                isExactOverall = true,
                unit = unit,
                materialLabel = material.nameEn,
                densityKgM3 = densityKgM3,
                inputSummary = listOf(
                    "Main OD" to "${UnitMath.format(mainOdIn, decimals)} ${unit.code}",
                    "Branch OD" to "${UnitMath.format(branchOdIn, decimals)} ${unit.code}",
                    "Angle" to "${UnitMath.format(angleDeg, 1)}°",
                    "Divisions" to "$divisions"
                ),
                results = listOf(
                    ResultItem("Branch Circumference", "برانچ محیط", UnitMath.format(UnitMath.fromMm(circ, unit), decimals), unit.code, isPrimary = true),
                    ResultItem("Max Saddle Depth", "زیادہ سے زیادہ سیڈل گہرائی", UnitMath.format(UnitMath.fromMm(maxRise, unit), decimals), unit.code, isPrimary = true),
                    ResultItem("Header Hole Arc Width", "ہیڈر ہول آرک چوڑائی", UnitMath.format(UnitMath.fromMm(holeMinor, unit), decimals), unit.code),
                    ResultItem("Header Hole Length", "ہیڈر ہول لمبائی", UnitMath.format(UnitMath.fromMm(holeMajor, unit), decimals), unit.code),
                    ResultItem("Cut Total Branch Length", "برانچ کی کل کٹ لمبائی", UnitMath.format(UnitMath.fromMm(branchLen + maxRise, unit), decimals), unit.code)
                ),
                steps = listOf(
                    CalcStep("Branch Circumference", "برانچ محیط", "C = π × d", "π × ${UnitMath.format(d, 1)}", "${UnitMath.format(circ, 2)} mm"),
                    CalcStep("Saddle Ordinate", "سیڈل آرڈینیٹ", "y(θ) = (R - √(R² - (r·sin θ)²)) / sin α", "R=${UnitMath.format(R, 1)}, r=${UnitMath.format(r, 1)}", "Max = ${UnitMath.format(maxRise, 2)} mm"),
                    CalcStep("Header Arc Hole", "ہیڈر ہول", "W = 2R·arcsin(r/R)", "2(${UnitMath.format(R, 1)})·arcsin(${UnitMath.format(r / R, 3)})", "${UnitMath.format(holeMinor, 2)} mm")
                ),
                drawingSpec = DrawingSpec.TeeTemplate(D, d, angleDeg, coords, holeMinor, holeMajor, unit),
                coordinateTable = CoordinateTable(
                    "Branch Cutting Template (${unit.code})",
                    "برانچ کٹنگ ٹیمپلیٹ (${unit.code})",
                    "Arc X", "Rise Y", "Cut L", rows
                )
            )
        )
    }
}
