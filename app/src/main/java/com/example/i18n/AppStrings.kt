package com.example.i18n

import com.example.model.CalculatorId

enum class AppLanguage(val code: String, val nativeName: String, val isRtl: Boolean) {
    ENGLISH("en", "English", false),
    URDU("ur", "اردو", true)
}

data class CalcText(val title: String, val subtitle: String, val shortName: String)

class AppStrings(val lang: AppLanguage) {
    private fun t(en: String, ur: String) = if (lang == AppLanguage.URDU) ur else en

    val isUrdu: Boolean get() = lang == AppLanguage.URDU
    val brandOwner: String get() = "AK DIGITAL CREATOR"
    val appTitle: String get() = t("FLAT PATTERN PRO", "فلیٹ پیٹرن پرو")
    val appSubtitle: String get() = t(
        "Professional Sheet Metal & Fabrication Calculator",
        "پروفیشنل شیٹ میٹل اور فیبریکیشن کیلکولیٹر"
    )
    val offlineBadge: String get() = t("OFFLINE READY", "آف لائن دستیاب")
    val exactBadge: String get() = t("EXACT MATH", "عین ریاضیاتی")
    val approxBadge: String get() = t("ESTIMATE", "تخمینی")

    // Navigation
    val navHome: String get() = t("Home", "ہوم")
    val navCalcs: String get() = t("Calcs", "کیلکولیٹرز")
    val navDrawings: String get() = t("Draw", "ڈرائنگز")
    val navFavorites: String get() = t("Favs", "پسندیدہ")
    val navHistory: String get() = t("Hist", "ہسٹری")
    val navSettings: String get() = t("Set", "سیٹنگز")

    // Dashboard & Sections
    val searchPlaceholder: String get() = t("Search 16 calculators…", "16 کیلکولیٹرز تلاش کریں…")
    val favoritesTitle: String get() = t("Favorites", "پسندیدہ")
    val recentlyUsedTitle: String get() = t("Recently Used", "حال ہی میں استعمال شدہ")
    val allCategoriesTitle: String get() = t("Engineering Modules", "انجینئرنگ ماڈیولز")
    val modulesCountLabel: String get() = t("16 Pro Calculators", "16 پرو کیلکولیٹرز")
    val offlineModulesLabel: String get() = t("100% Offline Engine", "100% آف لائن انجن")
    val quickToolsLabel: String get() = t("Quick Access", "فوری رسائی")

    // Calculator screen
    val inputsTitle: String get() = t("Input Dimensions", "ان پٹ پیمائشیں")
    val resultsTitle: String get() = t("Calculated Results", "حساب شدہ نتائج")
    val drawingTitle: String get() = t("2D Technical Drawing", "2D تکنیکی ڈرائنگ")
    val formulasTitle: String get() = t("Formulas & Steps", "فارمولے اور مراحل")
    val coordinatesTitle: String get() = t("Development Coordinates", "ڈیولپمنٹ کوآرڈینیٹس")
    val unitLabel: String get() = t("Unit", "یونٹ")
    val materialLabel: String get() = t("Material", "میٹریل")
    val densityLabel: String get() = t("Density (kg/m³)", "کثافت (kg/m³)")
    val modeLabel: String get() = t("Configuration", "قسم / ترتیب")
    val exportPdf: String get() = t("Export PDF", "PDF بنائیں")
    val sharePdf: String get() = t("Share", "شیئر کریں")
    val saveCalc: String get() = t("Save", "محفوظ")
    val savedToast: String get() = t("Saved to offline history", "آف لائن ہسٹری میں محفوظ ہو گیا")
    val resetInputs: String get() = t("Reset", "ری سیٹ")
    val fullscreenDrawing: String get() = t("Print View", "پرنٹ ویو")
    val zoomIn: String get() = t("Zoom In", "زوم ان")
    val zoomOut: String get() = t("Zoom Out", "زوم آؤٹ")
    val resetView: String get() = t("Reset View", "ویو ری سیٹ")
    val showGrid: String get() = t("Grid", "گرڈ")
    val back: String get() = t("Back", "واپس")
    val optionalTag: String get() = t("Optional", "اختیاری")
    val exactNote: String get() = t(
        "Theoretical exact geometric results computed offline.",
        "آف لائن عین جیومیٹریکل فارمولوں سے حاصل کردہ نتائج۔"
    )
    val approxNote: String get() = t(
        "Includes practical fabrication allowance / approximate estimate.",
        "اس میں عملی فیبریکیشن الاؤنس / تخمینی قدر شامل ہے۔"
    )
    val notesTitle: String get() = t("Engineering Notes", "انجینئرنگ نوٹس")
    val favoriteAdd: String get() = t("Add to Favorites", "پسندیدہ میں شامل کریں")
    val favoriteRemove: String get() = t("Remove Favorite", "پسندیدہ سے ہٹائیں")
    val pdfExportError: String get() = t("Unable to export PDF report.", "PDF رپورٹ تیار نہیں ہو سکی۔")

    // Empty states
    val emptyFavoritesTitle: String get() = t("No Favorite Calculators Yet", "ابھی کوئی پسندیدہ کیلکولیٹر نہیں")
    val emptyFavoritesBody: String get() = t(
        "Tap the star icon on any calculator card or screen to pin it here for quick workshop access.",
        "فوری ورکشاپ رسائی کے لیے کسی بھی کیلکولیٹر پر اسٹار آئیکن دبائیں۔"
    )
    val emptyHistoryTitle: String get() = t("No Saved Calculations", "کوئی محفوظ شدہ حساب نہیں")
    val emptyHistoryBody: String get() = t(
        "Use the Save button inside any calculator to archive inputs, results, and formulas offline.",
        "کسی بھی کیلکولیٹر میں Save بٹن دبائیں تاکہ نتائج آف لائن محفوظ رہیں۔"
    )
    val emptySearchTitle: String get() = t("No Matching Modules", "کوئی ملتا جلتا ماڈیول نہیں")
    val emptySearchBody: String get() = t(
        "Try searching for pipe, cone, tank, flange, elbow, or measurement.",
        "پائپ، کون، ٹینک، فلانج، ایلبو یا پیمائش تلاش کریں۔"
    )
    val clearAll: String get() = t("Clear All", "سب صاف کریں")
    val delete: String get() = t("Delete", "حذف کریں")
    val reload: String get() = t("Open", "کھولیں")
    val cancel: String get() = t("Cancel", "منسوخ")
    val confirmClearTitle: String get() = t("Clear History?", "ہسٹری صاف کریں؟")
    val confirmClearBody: String get() = t(
        "This will permanently delete all saved calculation records from offline storage.",
        "اس سے تمام محفوظ حساب کتاب مستقل طور پر حذف ہو جائیں گے۔"
    )

    // Settings
    val settingsTitle: String get() = t("Settings", "سیٹنگز")
    val languageTitle: String get() = t("Language / زبان", "زبان / Language")
    val languageDesc: String get() = t(
        "Switch between English (LTR) and Urdu (RTL) layout",
        "انگریزی (LTR) اور اردو (RTL) کے درمیان تبدیل کریں"
    )
    val defaultUnitTitle: String get() = t("Default Length Unit", "ڈیفالٹ لمبائی یونٹ")
    val defaultMaterialTitle: String get() = t("Default Material", "ڈیفالٹ میٹریل")
    val precisionTitle: String get() = t("Decimal Precision", "اعشاریہ درستگی")
    val precisionDigits: String get() = t("decimal places", "اعشاریہ ہندسے")
    val aboutTitle: String get() = t("About Flat Pattern Pro", "فلیٹ پیٹرن پرو کے بارے میں")
    val aboutDesc: String get() = t(
        "Built for mechanical engineers, sheet metal fabricators, welders, pipe fitters, and workshop technicians. All calculations, 2D CAD drawings, history, and PDF reports operate 100% offline.",
        "مکینیکل انجینئرز، شیٹ میٹل فیبریکیٹرز، ویلڈرز، پائپ فٹرز اور ورکشاپ ٹیکنیشنز کے لیے تیار کیا گیا۔ تمام حسابات، 2D ڈرائنگز، ہسٹری اور PDF رپورٹس 100% آف لائن کام کرتے ہیں۔"
    )
    val versionLabel: String get() = t("Version 1.0 • Production Offline Edition", "ورژن 1.0 • آف لائن ایڈیشن")
    val storageStatusTitle: String get() = t("Offline Database", "آف لائن ڈیٹابیس")
    val storageStatusBody: String get() = t(
        "Favorites, history & measurements stored locally on device.",
        "پسندیدہ، ہسٹری اور پیمائشیں ڈیوائس پر مقامی طور پر محفوظ ہیں۔"
    )

    // Measurement Tool
    val measTitle: String get() = t("Digital Measurement Tool", "ڈیجیٹل پیمائش کیلکولیٹر")
    val measValueLabel: String get() = t("Dimension Value", "پیمائش کی قدر")
    val measFeetLabel: String get() = t("Feet (ft)", "فٹ (ft)")
    val measInchesLabel: String get() = t("Inches (in)", "انچ (in)")
    val measFractionLabel: String get() = t("Fraction Precision", "کسر درستگی")
    val measResultUnit: String get() = t("Display Result In", "نتیجہ اس یونٹ میں دکھائیں")
    val measAddBtn: String get() = t("Add to Stack", "اسٹیک میں شامل کریں")
    val measRunningTotal: String get() = t("Running Total", "کل مجموعہ")
    val measHistoryTitle: String get() = t("Measurement Entries", "پیمائش کا ریکارڈ")
    val measNotePlaceholder: String get() = t("Optional note (e.g., Shell cut A)", "نوٹ (اختیاری)")
    val measEmptyHint: String get() = t(
        "Enter dimensions in mm, cm, m, in, ft, or ft-in and add, subtract, multiply, or divide.",
        "ملی میٹر، سینٹی میٹر، میٹر، انچ یا فٹ میں پیمائش درج کر کے جمع، تفریق، ضرب یا تقسیم کریں۔"
    )

    // Unit Converter
    val convTitle: String get() = t("Engineering Unit Converter", "انجینئرنگ یونٹ کنورٹر")
    val convCategory: String get() = t("Category", "زمرہ")
    val convFrom: String get() = t("From Unit", "اس یونٹ سے")
    val convTo: String get() = t("To Unit", "اس یونٹ میں")
    val convValue: String get() = t("Input Value", "درج قدر")
    val convAllUnits: String get() = t("All Equivalent Values", "تمام مساوی اقدار")

    // Drawings Gallery
    val drawingsTitle: String get() = t("2D Blueprint Library", "2D بلیو پرنٹ لائبریری")
    val drawingsSubtitle: String get() = t(
        "Interactive vector drawings updated live from your saved drafts.",
        "آپ کی محفوظ شدہ پیمائشوں سے براہ راست اپ ڈیٹ ہونے والی 2D ڈرائنگز۔"
    )
    val openCalculator: String get() = t("Edit Inputs", "پیمائش تبدیل کریں")

    // PDF Print Disclaimer
    val pdfReadyToast: String get() = t("PDF report generated & ready to share", "PDF رپورٹ تیار اور شیئر کے لیے دستیاب ہے")

    fun calcText(id: CalculatorId): CalcText = when (id) {
        CalculatorId.PIPE -> CalcText(
            t("Pipe Fabrication", "پائپ فیبریکیشن"),
            t("Circumference, cut layout, branch intersection & weight", "محیط، کٹنگ لے آؤٹ، برانچ انٹر سیکشن اور وزن"),
            t("Pipe", "پائپ")
        )
        CalculatorId.CONE -> CalcText(
            t("Cone Development", "کون ڈیولپمنٹ"),
            t("Full, concentric & eccentric cone flat patterns", "مکمل، مرکزی اور غیر مرکزی کون فلیٹ پیٹرن"),
            t("Cone", "کون")
        )
        CalculatorId.FRUSTUM -> CalcText(
            t("Frustum Development", "فرسٹم ڈیولپمنٹ"),
            t("Truncated cone radii, sector angle & scaled layout", "کٹے ہوئے کون کا رداس، زاویہ اور فلیٹ لے آؤٹ"),
            t("Frustum", "فرسٹم")
        )
        CalculatorId.ELBOW -> CalcText(
            t("Elbow / Bend", "ایلبو / بینڈ"),
            t("45°, 90°, custom mitered elbows & sheet bend allowance", "45°، 90°، سیگمنٹڈ ایلبو اور شیٹ بینڈ الاؤنس"),
            t("Elbow", "ایلبو")
        )
        CalculatorId.TEE -> CalcText(
            t("Tee Development", "ٹی ڈیولپمنٹ"),
            t("Equal, unequal & angled branch cutting templates", "برابر، غیر برابر اور زاویہ دار برانچ ٹیمپلیٹ"),
            t("Tee", "ٹی")
        )
        CalculatorId.TANK -> CalcText(
            t("Tank Fabrication", "ٹینک فیبریکیشن"),
            t("Cylindrical, rectangular, hopper & frustum tank specs", "گول، مستطیل، ہاپر اور فرسٹم ٹینک کی تفصیل"),
            t("Tank", "ٹینک")
        )
        CalculatorId.SHEET_METAL -> CalcText(
            t("Sheet Metal", "شیٹ میٹل"),
            t("Bend deduction, K-factor, nesting yield & wastage", "بینڈ ڈیڈکشن، K-فیکٹر، نیسٹنگ اور ضیاع"),
            t("Sheet", "شیٹ")
        )
        CalculatorId.WEIGHT -> CalcText(
            t("Weight Calculator", "وزن کیلکولیٹر"),
            t("Pipes, plates, bars, angle, channel, I-beam & custom", "پائپ، پلیٹ، بار، اینگل، چینل، آئی بیم"),
            t("Weight", "وزن")
        )
        CalculatorId.VOLUME -> CalcText(
            t("Volume Calculator", "حجم کیلکولیٹر"),
            t("3D vessel capacities, formulas & step-by-step math", "3D گنجائش، فارمولے اور تفصیلی حساب"),
            t("Volume", "حجم")
        )
        CalculatorId.SURFACE_AREA -> CalcText(
            t("Surface Area", "سطحی رقبہ"),
            t("Plate & curved surface area plus coating estimate", "پلیٹ اور گولائی کا رقبہ اور پینٹ کا تخمینہ"),
            t("Area", "رقبہ")
        )
        CalculatorId.HEAT_EXCHANGER -> CalcText(
            t("Heat Exchanger", "ہیٹ ایکسچینجر"),
            t("Shell volume, tube pitch, surface area & sheet layout", "شیل حجم، ٹیوب پچ، سطحی رقبہ اور ڈرائنگ"),
            t("Exchanger", "ایکسچینجر")
        )
        CalculatorId.FLANGE -> CalcText(
            t("Flange Calculator", "فلانج کیلکولیٹر"),
            t("Slip-on, weld neck, blind, bolt circle & hole coords", "سلپ آن، ویلڈ نیک، بلائنڈ اور بولٹ سرکل"),
            t("Flange", "فلانج")
        )
        CalculatorId.NOZZLE -> CalcText(
            t("Nozzle Calculator", "نوزل کیلکولیٹر"),
            t("Opening ellipse, repad check & saddle cutting curve", "اوپننگ بیضوی، ری پیڈ چیک اور سیڈل کٹنگ"),
            t("Nozzle", "نوزل")
        )
        CalculatorId.COIL -> CalcText(
            t("Coil Development", "کوائل ڈیولپمنٹ"),
            t("Spiral flat coil & cylindrical helical strip length", "اسپائرل اور ہیلیکل کوائل پٹی کی لمبائی"),
            t("Coil", "کوائل")
        )
        CalculatorId.MEASUREMENT -> CalcText(
            t("Measurement Tool", "پیمائش کیلکولیٹر"),
            t("Multi-unit +, −, ×, ÷ with fractional inch output", "مکس یونٹ جمع، تفریق اور کسری انچ"),
            t("Measure", "پیمائش")
        )
        CalculatorId.UNIT_CONVERSION -> CalcText(
            t("Unit Conversion", "یونٹ کنورژن"),
            t("Length, area, volume, weight, pressure, temp & density", "لمبائی، رقبہ، حجم، وزن، پریشر اور درجہ حرارت"),
            t("Convert", "کنورٹ")
        )
    }
}
