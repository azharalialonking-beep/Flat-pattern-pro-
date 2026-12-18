package com.example.calculations

import com.example.model.LengthUnit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

object UnitMath {
    const val TWO_PI = 2.0 * PI

    fun degToRad(deg: Double): Double = deg * PI / 180.0
    fun radToDeg(rad: Double): Double = rad * 180.0 / PI

    fun parseDouble(raw: String?): Double? {
        val cleaned = raw?.trim()?.replace(",", "") ?: return null
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun parsePositive(raw: String?): Double? = parseDouble(raw)?.takeIf { it > 0.0 }
    fun parseNonNegative(raw: String?): Double? = parseDouble(raw)?.takeIf { it >= 0.0 }

    fun toMm(value: Double, unit: LengthUnit): Double = unit.toMmValue(value)
    fun fromMm(mm: Double, unit: LengthUnit): Double = unit.fromMm(mm)

    fun format(value: Double, decimals: Int = 2): String {
        if (!value.isFinite()) return "—"
        val d = decimals.coerceIn(0, 6)
        val rounded = if (abs(value) < 1e-10) 0.0 else value
        return String.format(Locale.US, "%.${d}f", rounded)
    }

    fun formatSmart(value: Double, decimals: Int = 2): String {
        if (!value.isFinite()) return "—"
        val absVal = abs(value)
        return when {
            absVal == 0.0 -> "0"
            absVal < 0.01 -> String.format(Locale.US, "%.4f", value)
            absVal >= 1_000_000.0 -> String.format(Locale.US, "%.2e", value)
            else -> format(value, decimals)
        }
    }

    fun formatLengthMm(mm: Double, unit: LengthUnit, decimals: Int = 2): String {
        return "${format(fromMm(mm, unit), decimals)} ${unit.code}"
    }

    /** Formats millimetres as feet + inches + nearest fraction (e.g. 4' 11 1/16"). */
    fun formatFeetInchesFraction(mm: Double, denominator: Int = 16): String {
        val sign = if (mm < 0) "-" else ""
        val totalInches = abs(mm) / 25.4
        val feet = (totalInches / 12.0).toLong()
        val remInches = totalInches - feet * 12.0
        var wholeInches = remInches.toLong()
        val fracPart = remInches - wholeInches
        var numerator = (fracPart * denominator).roundToLong()
        var adjFeet = feet
        if (numerator >= denominator) {
            numerator -= denominator
            wholeInches += 1
        }
        if (wholeInches >= 12) {
            wholeInches -= 12
            adjFeet += 1
        }
        val fracStr = if (numerator > 0) {
            val g = gcd(numerator, denominator.toLong())
            " ${numerator / g}/${denominator / g}"
        } else ""
        return if (adjFeet > 0) {
            "$sign$adjFeet' $wholeInches$fracStr\""
        } else {
            "$sign$wholeInches$fracStr\""
        }
    }

    fun formatFractionalInches(mm: Double, denominator: Int = 16): String {
        val sign = if (mm < 0) "-" else ""
        val totalInches = abs(mm) / 25.4
        var whole = totalInches.toLong()
        val fracPart = totalInches - whole
        var num = (fracPart * denominator).roundToLong()
        if (num >= denominator) {
            num -= denominator
            whole += 1
        }
        return if (num > 0) {
            val g = gcd(num, denominator.toLong())
            "$sign$whole ${num / g}/${denominator / g}\""
        } else {
            "$sign$whole\""
        }
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = abs(a)
        var y = abs(b)
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return if (x == 0L) 1L else x
    }

    fun cylinderWeightKg(odMm: Double, wallMm: Double, lengthMm: Double, densityKgM3: Double): Double {
        val idMm = (odMm - 2.0 * wallMm).coerceAtLeast(0.0)
        val areaMm2 = PI / 4.0 * (odMm.pow(2) - idMm.pow(2))
        val volM3 = areaMm2 * lengthMm * 1e-9
        return volM3 * densityKgM3
    }
}
