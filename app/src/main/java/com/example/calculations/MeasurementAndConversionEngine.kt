package com.example.calculations

import com.example.model.*

enum class ConvCategory(val labelEn: String, val labelUr: String, val units: List<ConvUnit>) {
    LENGTH("Length", "لمبائی", listOf(
        ConvUnit("mm", "Millimetre", 0.001),
        ConvUnit("cm", "Centimetre", 0.01),
        ConvUnit("m", "Metre", 1.0),
        ConvUnit("km", "Kilometre", 1000.0),
        ConvUnit("in", "Inch", 0.0254),
        ConvUnit("ft", "Foot", 0.3048),
        ConvUnit("yd", "Yard", 0.9144),
        ConvUnit("mi", "Mile", 1609.344)
    )),
    AREA("Area", "رقبہ", listOf(
        ConvUnit("mm²", "Sq. mm", 1e-6),
        ConvUnit("cm²", "Sq. cm", 1e-4),
        ConvUnit("m²", "Sq. m", 1.0),
        ConvUnit("in²", "Sq. in", 0.00064516),
        ConvUnit("ft²", "Sq. ft", 0.09290304)
    )),
    VOLUME("Volume", "حجم", listOf(
        ConvUnit("mL", "Millilitre", 1e-6),
        ConvUnit("L", "Litre", 0.001),
        ConvUnit("m³", "Cubic m", 1.0),
        ConvUnit("in³", "Cubic in", 1.6387064e-5),
        ConvUnit("ft³", "Cubic ft", 0.0283168466),
        ConvUnit("gal (US)", "US Gallon", 0.0037854118),
        ConvUnit("gal (UK)", "UK Gallon", 0.00454609)
    )),
    WEIGHT("Weight / Mass", "وزن / کمیت", listOf(
        ConvUnit("g", "Gram", 0.001),
        ConvUnit("kg", "Kilogram", 1.0),
        ConvUnit("t", "Metric Tonne", 1000.0),
        ConvUnit("lb", "Pound", 0.45359237),
        ConvUnit("oz", "Ounce", 0.0283495231),
        ConvUnit("st", "Short Ton", 907.18474)
    )),
    PRESSURE("Pressure", "پریشر", listOf(
        ConvUnit("Pa", "Pascal", 1.0),
        ConvUnit("kPa", "Kilopascal", 1000.0),
        ConvUnit("MPa", "Megapascal", 1_000_000.0),
        ConvUnit("bar", "Bar", 100_000.0),
        ConvUnit("psi", "PSI", 6894.75729),
        ConvUnit("atm", "Atmosphere", 101325.0)
    )),
    TEMPERATURE("Temperature", "درجہ حرارت", listOf(
        ConvUnit("°C", "Celsius", 1.0),
        ConvUnit("°F", "Fahrenheit", 1.0),
        ConvUnit("K", "Kelvin", 1.0)
    )),
    ANGLE("Angle", "زاویہ", listOf(
        ConvUnit("deg", "Degree (°)", 1.0),
        ConvUnit("rad", "Radian", 57.29577951308232),
        ConvUnit("grad", "Gradian", 0.9)
    )),
    DENSITY("Density", "کثافت", listOf(
        ConvUnit("kg/m³", "kg/m³", 1.0),
        ConvUnit("g/cm³", "g/cm³", 1000.0),
        ConvUnit("lb/ft³", "lb/ft³", 16.0184634),
        ConvUnit("lb/in³", "lb/in³", 27679.9047)
    )),
    FLOW("Flow Rate", "بہاؤ کی شرح", listOf(
        ConvUnit("L/min", "L/min", 1.0),
        ConvUnit("L/s", "L/s", 60.0),
        ConvUnit("m³/h", "m³/h", 16.6666667),
        ConvUnit("GPM (US)", "US GPM", 3.78541178)
    ))
}

data class ConvUnit(val code: String, val name: String, val toBaseFactor: Double)

object ConversionEngine {
    fun convert(value: Double, category: ConvCategory, from: ConvUnit, to: ConvUnit): Double {
        if (category == ConvCategory.TEMPERATURE) {
            val celsius = when (from.code) {
                "°C" -> value
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            return when (to.code) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        }
        val base = value * from.toBaseFactor
        return base / to.toBaseFactor
    }
}

data class CalculatorConfig(
    val id: CalculatorId,
    val modes: List<ModeOption> = emptyList(),
    val fieldsByMode: (String) -> List<InputFieldDef>,
    val showMaterial: Boolean = true
)

object EngineeringDispatcher {

    fun configFor(id: CalculatorId): CalculatorConfig = when (id) {
        CalculatorId.PIPE -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("straight", "Straight Pipe", "سیدھا پائپ"),
                ModeOption("miter", "Miter Cut", "مائٹر کٹ"),
                ModeOption("intersection", "Branch Saddle", "برانچ سیڈل")
            ),
            fieldsByMode = { mode ->
                buildList {
                    add(InputFieldDef("od", "Pipe Outside Dia (OD)", "پائپ کا بیرونی قطر (OD)", "219.1"))
                    add(InputFieldDef("wall", "Wall Thickness (t)", "وال تھکنس (t)", "8.18"))
                    add(InputFieldDef("length", "Pipe Length (L)", "پائپ کی لمبائی (L)", "1200"))
                    if (mode == "intersection") {
                        add(InputFieldDef("branch_od", "Branch Pipe OD", "برانچ پائپ قطر", "114.3"))
                    }
                    if (mode == "miter" || mode == "intersection") {
                        add(InputFieldDef("angle", "Cut / Branch Angle", "کٹ / برانچ زاویہ", if (mode == "miter") "45" else "90", isDimension = false, isAngle = true, unitSuffix = "°"))
                        add(InputFieldDef("divisions", "Template Divisions", "ٹیمپلیٹ تقسیم", "12", isDimension = false, isInteger = true))
                    }
                }
            }
        )
        CalculatorId.CONE -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("concentric", "Concentric", "مرکزی"),
                ModeOption("full", "Full Cone", "مکمل کون"),
                ModeOption("eccentric", "Eccentric", "غیر مرکزی")
            ),
            fieldsByMode = { mode ->
                buildList {
                    add(InputFieldDef("d_large", "Large Diameter (D)", "بڑا قطر (D)", "600"))
                    if (mode != "full") {
                        add(InputFieldDef("d_small", "Small Diameter (d)", "چھوٹا قطر (d)", "250", optional = mode == "concentric"))
                    }
                    add(InputFieldDef("height", "Vertical Height (H)", "عمودی اونچائی (H)", "450"))
                    add(InputFieldDef("thickness", "Plate Thickness (t)", "پلیٹ موٹائی (t)", "3", optional = true))
                    add(InputFieldDef("divisions", "Divisions", "تقسیم", "12", isDimension = false, isInteger = true))
                    if (mode == "eccentric") {
                        add(InputFieldDef("eccentricity", "Offset Eccentricity (e)", "آفسیٹ (e)", "80"))
                    }
                }
            }
        )
        CalculatorId.FRUSTUM -> CalculatorConfig(
            id = id,
            modes = listOf(ModeOption("frustum", "Standard Frustum", "معیاری فرسٹم")),
            fieldsByMode = {
                listOf(
                    InputFieldDef("d_large", "Bottom Diameter (D)", "نچلا قطر (D)", "800"),
                    InputFieldDef("d_small", "Top Diameter (d)", "اوپری قطر (d)", "350"),
                    InputFieldDef("height", "Vertical Height (H)", "عمودی اونچائی (H)", "500"),
                    InputFieldDef("thickness", "Plate Thickness (t)", "پلیٹ موٹائی (t)", "4", optional = true),
                    InputFieldDef("divisions", "Divisions", "تقسیم", "12", isDimension = false, isInteger = true)
                )
            }
        )
        CalculatorId.ELBOW -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("elbow_90", "90° Elbow", "90° ایلبو"),
                ModeOption("elbow_45", "45° Elbow", "45° ایلبو"),
                ModeOption("custom", "Custom Angle", "مخصوص زاویہ"),
                ModeOption("sheet_bend", "Sheet Bend", "شیٹ بینڈ")
            ),
            fieldsByMode = { mode ->
                if (mode == "sheet_bend") listOf(
                    InputFieldDef("leg_a", "Flange Length A", "فلینج لمبائی A", "120"),
                    InputFieldDef("leg_b", "Flange Length B", "فلینج لمبائی B", "80"),
                    InputFieldDef("radius", "Inside Bend Radius (R)", "اندرونی رداس (R)", "6"),
                    InputFieldDef("thickness", "Sheet Thickness (t)", "شیٹ موٹائی (t)", "3"),
                    InputFieldDef("angle", "Bend Angle", "بینڈ زاویہ", "90", isDimension = false, isAngle = true, unitSuffix = "°"),
                    InputFieldDef("k_factor", "K-Factor", "K-فیکٹر", "0.44", isDimension = false)
                ) else buildList {
                    add(InputFieldDef("od", "Pipe Diameter (OD)", "پائپ قطر (OD)", "250"))
                    add(InputFieldDef("radius", "Centerline Radius (CLR)", "سینٹر لائن رداس", "375"))
                    if (mode == "custom") {
                        add(InputFieldDef("angle", "Total Elbow Angle", "کل ایلبو زاویہ", "60", isDimension = false, isAngle = true, unitSuffix = "°"))
                    }
                    add(InputFieldDef("segments", "Number of Segments", "سیگمنٹس کی تعداد", "4", isDimension = false, isInteger = true))
                    add(InputFieldDef("thickness", "Wall Thickness (t)", "وال تھکنس", "4", optional = true))
                }
            }
        )
        CalculatorId.TEE -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("equal", "Equal Tee", "برابر ٹی"),
                ModeOption("unequal", "Unequal Tee", "غیر برابر ٹی"),
                ModeOption("angled", "Angled Branch", "زاویہ دار برانچ")
            ),
            fieldsByMode = { mode ->
                buildList {
                    add(InputFieldDef("main_od", "Main Pipe OD", "مین پائپ قطر", "300"))
                    if (mode != "equal") {
                        add(InputFieldDef("branch_od", "Branch Pipe OD", "برانچ پائپ قطر", "180"))
                    }
                    if (mode == "angled") {
                        add(InputFieldDef("angle", "Branch Angle", "برانچ زاویہ", "45", isDimension = false, isAngle = true, unitSuffix = "°"))
                    }
                    add(InputFieldDef("branch_len", "Branch Stub Length", "برانچ لمبائی", "250", optional = true))
                    add(InputFieldDef("divisions", "Divisions", "تقسیم", "12", isDimension = false, isInteger = true))
                }
            }
        )
        CalculatorId.TANK -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("cyl_vert", "Vert. Cylinder", "عمودی گول"),
                ModeOption("cyl_horiz", "Horiz. Cylinder", "افقی گول"),
                ModeOption("rectangular", "Rectangular", "مستطیل"),
                ModeOption("square", "Square", "مربع"),
                ModeOption("conical", "Conical", "مخروطی"),
                ModeOption("conical_bottom", "Conical Bottom", "مخروطی پیندہ"),
                ModeOption("rect_hopper", "Rect. Hopper", "مستطیل ہاپر"),
                ModeOption("circ_hopper", "Circ. Hopper", "گول ہاپر"),
                ModeOption("frustum", "Frustum Tank", "فرسٹم ٹینک")
            ),
            fieldsByMode = { mode ->
                buildList {
                    val aLabel = if (mode.contains("cyl") || mode.contains("conical") || mode == "circ_hopper" || mode == "frustum")
                        "Diameter (Ø)" to "قطر (Ø)" else "Length (L)" to "لمبائی (L)"
                    add(InputFieldDef("dim_a", aLabel.first, aLabel.second, "1500"))
                    if (mode == "rectangular" || mode == "rect_hopper") {
                        add(InputFieldDef("dim_b", "Width (W)", "چوڑائی (W)", "1000"))
                    }
                    add(InputFieldDef("height", if (mode == "cyl_horiz") "Tank Length (L)" else "Height (H)", if (mode == "cyl_horiz") "ٹینک لمبائی" else "اونچائی (H)", "2200"))
                    if (mode == "conical_bottom" || mode == "circ_hopper" || mode == "frustum") {
                        add(InputFieldDef("bottom_h", if (mode == "conical_bottom") "Cone Bottom Height" else "Bottom Opening Ø", if (mode == "conical_bottom") "کون اونچائی" else "نچلا قطر", "450", optional = true))
                    }
                    add(InputFieldDef("thickness", "Plate Thickness (t)", "پلیٹ موٹائی (t)", "5", optional = true))
                }
            }
        )
        CalculatorId.SHEET_METAL -> CalculatorConfig(
            id = id,
            fieldsByMode = {
                listOf(
                    InputFieldDef("part_len", "Part Length", "پارٹ لمبائی", "600"),
                    InputFieldDef("part_wid", "Part Width", "پارٹ چوڑائی", "400"),
                    InputFieldDef("thickness", "Thickness (t)", "موٹائی (t)", "2"),
                    InputFieldDef("sheet_len", "Stock Sheet Length", "شیٹ لمبائی", "2440"),
                    InputFieldDef("sheet_wid", "Stock Sheet Width", "شیٹ چوڑائی", "1220"),
                    InputFieldDef("angle", "Bend Angle", "بینڈ زاویہ", "90", isDimension = false, isAngle = true, unitSuffix = "°"),
                    InputFieldDef("radius", "Inside Radius (R)", "اندرونی رداس", "3"),
                    InputFieldDef("k_factor", "K-Factor", "K-فیکٹر", "0.44", isDimension = false)
                )
            }
        )
        CalculatorId.WEIGHT -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("round_pipe", "Round Pipe", "گول پائپ"),
                ModeOption("square_pipe", "Square Pipe", "مربع پائپ"),
                ModeOption("rect_pipe", "Rect. Pipe", "مستطیل پائپ"),
                ModeOption("round_plate", "Round Plate", "گول پلیٹ"),
                ModeOption("square_plate", "Square Plate", "مربع پلیٹ"),
                ModeOption("rect_plate", "Rect. Plate", "مستطیل پلیٹ"),
                ModeOption("round_bar", "Round Bar", "گول بار"),
                ModeOption("flat_bar", "Flat Bar", "فلیٹ بار"),
                ModeOption("angle", "L-Angle", "اینگل"),
                ModeOption("channel", "Channel", "چینل"),
                ModeOption("ibeam", "I-Beam", "آئی بیم")
            ),
            fieldsByMode = { mode ->
                buildList {
                    val aLabel = when (mode) {
                        "round_pipe", "round_plate", "round_bar" -> "Diameter (Ø)" to "قطر (Ø)"
                        "square_pipe", "square_plate" -> "Side (A)" to "سائیڈ (A)"
                        "rect_plate", "sheet" -> "Length (A)" to "لمبائی (A)"
                        else -> "Height / Leg A" to "اونچائی / سائیڈ A"
                    }
                    add(InputFieldDef("dim_a", aLabel.first, aLabel.second, "150"))
                    if (mode in listOf("rect_pipe", "rect_plate", "angle", "channel", "ibeam")) {
                        add(InputFieldDef("dim_b", "Width / Flange B", "چوڑائی / فلانج B", "100"))
                    }
                    if (mode !in listOf("round_bar")) {
                        add(InputFieldDef("thickness", "Thickness (t)", "موٹائی (t)", "6"))
                    }
                    if (mode !in listOf("round_plate", "square_plate", "rect_plate")) {
                        add(InputFieldDef("length", "Length (L)", "لمبائی (L)", "3000"))
                    }
                    add(InputFieldDef("qty", "Quantity", "تعداد", "1", isDimension = false, isInteger = true))
                }
            }
        )
        CalculatorId.VOLUME, CalculatorId.SURFACE_AREA -> CalculatorConfig(
            id = id,
            showMaterial = false,
            modes = listOf(
                ModeOption("cylinder", "Cylinder", "سلنڈر"),
                ModeOption("cone", "Cone", "کون"),
                ModeOption("frustum", "Frustum", "فرسٹم"),
                ModeOption("sphere", "Sphere", "کرہ"),
                ModeOption("hemisphere", "Hemisphere", "نصف کرہ"),
                ModeOption("cube", "Cube", "مکعب"),
                ModeOption("prism", "Rect. Prism", "مستطیل"),
                ModeOption("pyramid", "Pyramid", "اہرام")
            ),
            fieldsByMode = { mode ->
                buildList {
                    val aLabel = when (mode) {
                        "cube" -> "Side (a)" to "سائیڈ (a)"
                        "prism", "pyramid" -> "Length (L)" to "لمبائی (L)"
                        "frustum" -> "Bottom Ø (D)" to "نچلا قطر (D)"
                        else -> "Diameter (Ø)" to "قطر (Ø)"
                    }
                    add(InputFieldDef("dim_a", aLabel.first, aLabel.second, "600"))
                    if (mode in listOf("frustum", "prism", "pyramid")) {
                        add(InputFieldDef("dim_b", if (mode == "frustum") "Top Ø (d)" else "Width (W)", if (mode == "frustum") "اوپری قطر" else "چوڑائی", "350"))
                    }
                    if (mode !in listOf("sphere", "hemisphere", "cube")) {
                        add(InputFieldDef("height", "Height (H)", "اونچائی (H)", "900"))
                    }
                    if (id == CalculatorId.SURFACE_AREA) {
                        add(InputFieldDef("coverage", "Paint Coverage (m²/L)", "پینٹ کوریج", "10", isDimension = false, optional = true))
                    }
                }
            }
        )
        CalculatorId.HEAT_EXCHANGER -> CalculatorConfig(
            id = id,
            fieldsByMode = {
                listOf(
                    InputFieldDef("shell_id", "Shell ID", "شیل اندرونی قطر", "600"),
                    InputFieldDef("shell_t", "Shell Thickness", "شیل موٹائی", "10"),
                    InputFieldDef("shell_len", "Shell Length", "شیل لمبائی", "3000"),
                    InputFieldDef("tube_od", "Tube OD", "ٹیوب بیرونی قطر", "25.4"),
                    InputFieldDef("tube_t", "Tube Wall Thickness", "ٹیوب موٹائی", "2.1"),
                    InputFieldDef("tube_count", "Tube Count", "ٹیوبوں کی تعداد", "64", isDimension = false, isInteger = true),
                    InputFieldDef("tube_len", "Tube Length", "ٹیوب لمبائی", "3000"),
                    InputFieldDef("tube_pitch", "Tube Pitch", "ٹیوب پچ", "32")
                )
            }
        )
        CalculatorId.FLANGE -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("slip_on", "Slip-On", "سلپ آن"),
                ModeOption("weld_neck", "Weld Neck", "ویلڈ نیک"),
                ModeOption("blind", "Blind", "بلائنڈ"),
                ModeOption("socket_weld", "Socket Weld", "ساکٹ ویلڈ"),
                ModeOption("custom", "Custom", "مخصوص")
            ),
            fieldsByMode = { mode ->
                buildList {
                    add(InputFieldDef("od", "Outside Diameter (OD)", "بیرونی قطر (OD)", "285"))
                    if (mode != "blind") {
                        add(InputFieldDef("id", "Inside Diameter (ID)", "اندرونی قطر (ID)", "168.3"))
                    }
                    add(InputFieldDef("bcd", "Bolt Circle Dia (BCD)", "بولٹ سرکل قطر (BCD)", "240"))
                    add(InputFieldDef("thickness", "Thickness (t)", "موٹائی (t)", "24"))
                    add(InputFieldDef("bolts", "Bolt Hole Count", "بولٹ سوراخ تعداد", "8", isDimension = false, isInteger = true))
                    add(InputFieldDef("bolt_dia", "Bolt Hole Dia", "بولٹ سوراخ قطر", "22"))
                }
            }
        )
        CalculatorId.NOZZLE -> CalculatorConfig(
            id = id,
            fieldsByMode = {
                listOf(
                    InputFieldDef("shell_od", "Shell OD", "شیل بیرونی قطر", "1200"),
                    InputFieldDef("nozzle_od", "Nozzle OD", "نوزل بیرونی قطر", "219.1"),
                    InputFieldDef("thickness", "Nozzle Wall (t)", "نوزل وال تھکنس", "8"),
                    InputFieldDef("angle", "Nozzle Angle", "نوزل زاویہ", "90", isDimension = false, isAngle = true, unitSuffix = "°"),
                    InputFieldDef("repad_od", "Repad OD", "ری پیڈ قطر", "360", optional = true),
                    InputFieldDef("repad_t", "Repad Thickness", "ری پیڈ موٹائی", "10", optional = true)
                )
            }
        )
        CalculatorId.COIL -> CalculatorConfig(
            id = id,
            modes = listOf(
                ModeOption("spiral", "Spiral / Sheet Roll", "اسپائرل / شیٹ رول"),
                ModeOption("cylindrical", "Cylindrical Coil", "سلنڈریکل کوائل")
            ),
            fieldsByMode = { mode ->
                buildList {
                    add(InputFieldDef("id", "Inner Diameter (ID)", "اندرونی قطر", "300"))
                    if (mode != "cylindrical") {
                        add(InputFieldDef("od", "Outer Diameter (OD)", "بیرونی قطر", "900", optional = true))
                    }
                    add(InputFieldDef("thickness", if (mode == "cylindrical") "Coil Pitch" else "Strip Thickness (t)", if (mode == "cylindrical") "کوائل پچ" else "پٹی موٹائی", if (mode == "cylindrical") "40" else "3"))
                    add(InputFieldDef("width", if (mode == "cylindrical") "Tube / Wire Ø" else "Strip Width (W)", if (mode == "cylindrical") "ٹیوب قطر" else "پٹی چوڑائی", if (mode == "cylindrical") "25" else "150"))
                    add(InputFieldDef("turns", "Turns (optional if OD set)", "چکروں کی تعداد", "12", isDimension = false, optional = mode != "cylindrical"))
                }
            }
        )
        CalculatorId.MEASUREMENT, CalculatorId.UNIT_CONVERSION -> CalculatorConfig(id, emptyList(), { emptyList() }, showMaterial = false)
    }

    fun defaultInputs(id: CalculatorId, mode: String): Map<String, String> =
        configFor(id).fieldsByMode(mode).associate { it.key to it.defaultValue }

    fun calculate(
        id: CalculatorId,
        inputs: Map<String, String>,
        mode: String,
        unit: LengthUnit,
        material: MaterialPreset,
        customDensity: String,
        decimals: Int
    ): CalcOutput {
        val density = if (material == MaterialPreset.CUSTOM) {
            UnitMath.parsePositive(customDensity)
                ?: return CalcOutput.Error("Enter a valid custom material density (kg/m³).", "درست کسٹم کثافت (kg/m³) درج کریں۔")
        } else material.densityKgPerM3

        return when (id) {
            CalculatorId.PIPE -> PipeConeElbowEngine.calculatePipe(inputs, mode, unit, material, density, decimals)
            CalculatorId.CONE, CalculatorId.FRUSTUM -> PipeConeElbowEngine.calculateConeOrFrustum(id, inputs, mode, unit, material, density, decimals)
            CalculatorId.ELBOW -> PipeConeElbowEngine.calculateElbowOrBend(inputs, mode, unit, material, density, decimals)
            CalculatorId.TEE -> PipeConeElbowEngine.calculateTee(inputs, mode, unit, material, density, decimals)
            CalculatorId.TANK -> TankSheetWeightEngine.calculateTank(inputs, mode, unit, material, density, decimals)
            CalculatorId.SHEET_METAL -> TankSheetWeightEngine.calculateSheetMetal(inputs, unit, material, density, decimals)
            CalculatorId.WEIGHT -> TankSheetWeightEngine.calculateWeight(inputs, mode, unit, material, density, decimals)
            CalculatorId.VOLUME, CalculatorId.SURFACE_AREA -> TankSheetWeightEngine.calculateVolumeOrSurface(id, inputs, mode, unit, material, density, decimals)
            CalculatorId.HEAT_EXCHANGER -> IndustrialModulesEngine.calculateHeatExchanger(inputs, unit, material, density, decimals)
            CalculatorId.FLANGE -> IndustrialModulesEngine.calculateFlange(inputs, mode, unit, material, density, decimals)
            CalculatorId.NOZZLE -> IndustrialModulesEngine.calculateNozzle(inputs, unit, material, density, decimals)
            CalculatorId.COIL -> IndustrialModulesEngine.calculateCoil(inputs, mode, unit, material, density, decimals)
            CalculatorId.MEASUREMENT, CalculatorId.UNIT_CONVERSION -> CalcOutput.Error("Use dedicated tool screen.", "مخصوص اسکرین استعمال کریں۔")
        }
    }
}
