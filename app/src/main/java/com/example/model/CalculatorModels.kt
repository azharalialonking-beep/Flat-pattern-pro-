package com.example.model

import androidx.annotation.StringRes

enum class LengthUnit(
    val code: String,
    val labelEn: String,
    val labelUr: String,
    val toMm: Double
) {
    MM("mm", "Millimetres (mm)", "ملی میٹر (mm)", 1.0),
    CM("cm", "Centimetres (cm)", "سینٹی میٹر (cm)", 10.0),
    M("m", "Metres (m)", "میٹر (m)", 1000.0),
    IN("in", "Inches (in)", "انچ (in)", 25.4),
    FT("ft", "Feet (ft)", "فٹ (ft)", 304.8);

    fun fromMm(mm: Double): Double = mm / toMm
    fun toMmValue(value: Double): Double = value * toMm
}

enum class MaterialPreset(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val densityKgPerM3: Double,
    val defaultKFactor: Double
) {
    MILD_STEEL("mild_steel", "Mild Steel", "مائلڈ اسٹیل", 7850.0, 0.44),
    STAINLESS_STEEL("ss_304", "Stainless Steel (304)", "اسٹین لیس اسٹیل (304)", 8000.0, 0.45),
    ALUMINIUM("aluminium", "Aluminium (6061)", "ایلومینیم (6061)", 2700.0, 0.40),
    COPPER("copper", "Copper", "تانبا (Copper)", 8960.0, 0.42),
    GALVANIZED_STEEL("gi_steel", "Galvanized Steel", "گیلوانائزڈ اسٹیل", 7870.0, 0.44),
    CUSTOM("custom", "Custom Density", "مخصوص کثافت", 7850.0, 0.44)
}

enum class CalculatorId(
    val id: String,
    val group: CalcGroup,
    val hasDrawing: Boolean = true,
    val isSpecialScreen: Boolean = false
) {
    PIPE("pipe", CalcGroup.FABRICATION, hasDrawing = true),
    CONE("cone", CalcGroup.DEVELOPMENT, hasDrawing = true),
    FRUSTUM("frustum", CalcGroup.DEVELOPMENT, hasDrawing = true),
    ELBOW("elbow", CalcGroup.FABRICATION, hasDrawing = true),
    TEE("tee", CalcGroup.DEVELOPMENT, hasDrawing = true),
    TANK("tank", CalcGroup.VESSELS, hasDrawing = true),
    SHEET_METAL("sheet_metal", CalcGroup.SHEET, hasDrawing = true),
    WEIGHT("weight", CalcGroup.PROPERTIES, hasDrawing = true),
    VOLUME("volume", CalcGroup.PROPERTIES, hasDrawing = true),
    SURFACE_AREA("surface_area", CalcGroup.PROPERTIES, hasDrawing = true),
    HEAT_EXCHANGER("heat_exchanger", CalcGroup.VESSELS, hasDrawing = true),
    FLANGE("flange", CalcGroup.FABRICATION, hasDrawing = true),
    NOZZLE("nozzle", CalcGroup.VESSELS, hasDrawing = true),
    COIL("coil", CalcGroup.DEVELOPMENT, hasDrawing = true),
    MEASUREMENT("measurement", CalcGroup.TOOLS, hasDrawing = false, isSpecialScreen = true),
    UNIT_CONVERSION("unit_conversion", CalcGroup.TOOLS, hasDrawing = false, isSpecialScreen = true);

    companion object {
        fun fromId(id: String): CalculatorId = entries.find { it.id == id } ?: PIPE
    }
}

enum class CalcGroup(val labelEn: String, val labelUr: String) {
    ALL("All", "تمام"),
    FABRICATION("Fabrication", "فیبریکیشن"),
    DEVELOPMENT("Development", "ڈیولپمنٹ"),
    VESSELS("Tanks & Vessels", "ٹینک اور ویسلز"),
    SHEET("Sheet Metal", "شیٹ میٹل"),
    PROPERTIES("Mass & Geometry", "وزن اور جیومیٹری"),
    TOOLS("Workshop Tools", "ورکشاپ ٹولز")
}

data class InputFieldDef(
    val key: String,
    val labelEn: String,
    val labelUr: String,
    val defaultValue: String,
    val isDimension: Boolean = true,
    val isInteger: Boolean = false,
    val isAngle: Boolean = false,
    val unitSuffix: String? = null,
    val helperEn: String = "",
    val helperUr: String = "",
    val optional: Boolean = false
)

data class ModeOption(
    val code: String,
    val labelEn: String,
    val labelUr: String
)

data class ResultItem(
    val labelEn: String,
    val labelUr: String,
    val value: String,
    val unit: String = "",
    val isPrimary: Boolean = false,
    val isExact: Boolean = true
)

data class CalcStep(
    val titleEn: String,
    val titleUr: String,
    val formula: String,
    val substitution: String,
    val result: String
)

data class CoordinateRow(
    val indexLabel: String,
    val col1: String,
    val col2: String,
    val col3: String = ""
)

data class CoordinateTable(
    val titleEn: String,
    val titleUr: String,
    val header1: String,
    val header2: String,
    val header3: String = "",
    val rows: List<CoordinateRow>
)

data class CalcSuccess(
    val calculatorId: CalculatorId,
    val titleEn: String,
    val titleUr: String,
    val modeLabelEn: String,
    val modeLabelUr: String,
    val isExactOverall: Boolean,
    val unit: LengthUnit,
    val materialLabel: String,
    val densityKgM3: Double,
    val inputSummary: List<Pair<String, String>>,
    val results: List<ResultItem>,
    val steps: List<CalcStep>,
    val drawingSpec: DrawingSpec?,
    val coordinateTable: CoordinateTable? = null,
    val notesEn: String? = null,
    val notesUr: String? = null
)

sealed class CalcOutput {
    data class Success(val data: CalcSuccess) : CalcOutput()
    data class Error(val messageEn: String, val messageUr: String) : CalcOutput()
}

data class Point2D(val x: Double, val y: Double)

sealed class DrawingSpec(val titleEn: String, val titleUr: String, val subtitle: String = "") {
    data class PipeLayout(
        val odMm: Double,
        val idMm: Double,
        val lengthMm: Double,
        val branchOdMm: Double,
        val branchAngleDeg: Double,
        val cutCurve: List<Point2D>,
        val unit: LengthUnit
    ) : DrawingSpec(
        "Pipe Cut & Flat Layout",
        "پائپ کٹنگ اور فلیٹ لے آؤٹ",
        "OD %.1f | L %.1f mm".format(odMm, lengthMm)
    )

    data class ConeFlatPattern(
        val outerRadiusMm: Double,
        val innerRadiusMm: Double,
        val sectorAngleDeg: Double,
        val largeDiaMm: Double,
        val smallDiaMm: Double,
        val heightMm: Double,
        val divisions: Int,
        val isEccentric: Boolean,
        val eccentricSlantLengths: List<Double>,
        val unit: LengthUnit
    ) : DrawingSpec(
        if (isEccentric) "Eccentric Cone Pattern" else "Cone / Frustum Flat Pattern",
        if (isEccentric) "غیر مرکزی کون پیٹرن" else "کون / فرسٹم فلیٹ پیٹرن",
        "θ %.1f° | R %.1f mm".format(sectorAngleDeg, outerRadiusMm)
    )

    data class ElbowMiter(
        val odMm: Double,
        val clrMm: Double,
        val totalAngleDeg: Double,
        val segments: Int,
        val cutAngleDeg: Double,
        val isSheetBend: Boolean,
        val bendLengthMm: Double,
        val bendAllowanceMm: Double,
        val unit: LengthUnit
    ) : DrawingSpec(
        if (isSheetBend) "Sheet Metal Bend Profile" else "Segmented Elbow Elevation",
        if (isSheetBend) "شیٹ میٹل بینڈ پروفائل" else "سیگمنٹڈ ایلبو ڈرائنگ",
        if (isSheetBend) "Angle %.1f° | BA %.2f mm".format(totalAngleDeg, bendAllowanceMm)
        else "%d Segs | %.1f° | Cut %.2f°".format(segments, totalAngleDeg, cutAngleDeg)
    )

    data class TeeTemplate(
        val mainOdMm: Double,
        val branchOdMm: Double,
        val angleDeg: Double,
        val coordinates: List<Point2D>,
        val holeMinorMm: Double,
        val holeMajorMm: Double,
        val unit: LengthUnit
    ) : DrawingSpec(
        "Tee Branch Cutting Template",
        "ٹی برانچ کٹنگ ٹیمپلیٹ",
        "Main %.1f | Branch %.1f | %.0f°".format(mainOdMm, branchOdMm, angleDeg)
    )

    data class TankSchematic(
        val tankType: String,
        val dimAMm: Double,
        val dimBMm: Double,
        val heightMm: Double,
        val bottomHeightMm: Double,
        val capacityLitres: Double,
        val unit: LengthUnit
    ) : DrawingSpec(
        "Tank Elevation & Cross-Section",
        "ٹینک ایلیویشن اور کراس سیکشن",
        "Capacity %.0f L".format(capacityLitres)
    )

    data class SheetLayout(
        val partLenMm: Double,
        val partWidMm: Double,
        val sheetLenMm: Double,
        val sheetWidMm: Double,
        val countPerSheet: Int,
        val utilizationPct: Double,
        val bendAllowanceMm: Double,
        val unit: LengthUnit
    ) : DrawingSpec(
        "Sheet Nesting & Utilization",
        "شیٹ نیسٹنگ اور استعمال",
        "%d pcs | %.1f%% yield".format(countPerSheet, utilizationPct)
    )

    data class ShapeCrossSection(
        val shapeCode: String,
        val labelA: String,
        val labelB: String,
        val labelC: String,
        val valueA: Double,
        val valueB: Double,
        val valueC: Double,
        val metricText: String
    ) : DrawingSpec(
        "Engineering Cross-Section",
        "انجینئرنگ کراس سیکشن",
        metricText
    )

    data class HeatExchangerLayout(
        val shellIdMm: Double,
        val tubeOdMm: Double,
        val tubePitchMm: Double,
        val tubeCount: Int,
        val shellLenMm: Double,
        val unit: LengthUnit
    ) : DrawingSpec(
        "Tube Sheet Layout & Pitch",
        "ٹیوب شیٹ لے آؤٹ اور پچ",
        "Shell Ø%.0f | %d Tubes".format(shellIdMm, tubeCount)
    )

    data class FlangeDrawing(
        val odMm: Double,
        val idMm: Double,
        val bcdMm: Double,
        val boltCount: Int,
        val boltHoleDiaMm: Double,
        val thicknessMm: Double,
        val flangeType: String,
        val unit: LengthUnit
    ) : DrawingSpec(
        "Flange Plan & Bolt Circle",
        "فلانج پلان اور بولٹ سرکل",
        "OD %.0f | BCD %.0f | %d×Ø%.1f".format(odMm, bcdMm, boltCount, boltHoleDiaMm)
    )

    data class NozzleTemplate(
        val shellOdMm: Double,
        val nozzleOdMm: Double,
        val repadOdMm: Double,
        val angleDeg: Double,
        val saddleCurve: List<Point2D>,
        val openingMajorMm: Double,
        val openingMinorMm: Double,
        val unit: LengthUnit
    ) : DrawingSpec(
        "Nozzle Saddle & Shell Opening",
        "نوزل سیڈل اور شیل اوپننگ",
        "Major %.1f | Minor %.1f mm".format(openingMajorMm, openingMinorMm)
    )

    data class SpiralCoilDrawing(
        val idMm: Double,
        val odMm: Double,
        val thicknessMm: Double,
        val turns: Double,
        val totalLenMm: Double,
        val isCylindrical: Boolean,
        val unit: LengthUnit
    ) : DrawingSpec(
        if (isCylindrical) "Cylindrical Helical Coil" else "Spiral Flat Coil Development",
        if (isCylindrical) "سلنڈریکل ہیلیکل کوائل" else "اسپائرل کوائل ڈیولپمنٹ",
        "%.1f Turns | L %.2f m".format(turns, totalLenMm / 1000.0)
    )
}
