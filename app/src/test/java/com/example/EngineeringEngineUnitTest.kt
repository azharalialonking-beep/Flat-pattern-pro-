package com.example

import com.example.calculations.*
import com.example.data.local.MeasurementEntryEntity
import com.example.model.*
import com.example.viewmodel.calculateRunningTotalMm
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

class EngineeringEngineUnitTest {

    @Test
    fun pipeCircumferenceAndWeight_areAccurate() {
        val out = EngineeringDispatcher.calculate(
            CalculatorId.PIPE,
            mapOf("od" to "200", "wall" to "10", "length" to "1000"),
            "straight", LengthUnit.MM, MaterialPreset.MILD_STEEL, "7850", 2
        )
        assertTrue(out is CalcOutput.Success)
        val data = (out as CalcOutput.Success).data
        val circ = data.results.first { it.labelEn.contains("Circumference") }.value.toDouble()
        assertEquals(PI * 200.0, circ, 0.05)

        val expectedWeight = PI / 4.0 * (200.0 * 200.0 - 180.0 * 180.0) * 1000.0 * 1e-9 * 7850.0
        val weight = data.results.first { it.labelEn == "Pipe Weight" }.value.toDouble()
        assertEquals(expectedWeight, weight, 0.05)
    }

    @Test
    fun pipeInvalidWallThickness_returnsError() {
        val out = EngineeringDispatcher.calculate(
            CalculatorId.PIPE,
            mapOf("od" to "100", "wall" to "55", "length" to "1000"),
            "straight", LengthUnit.MM, MaterialPreset.MILD_STEEL, "7850", 2
        )
        assertTrue(out is CalcOutput.Error)
    }

    @Test
    fun coneDevelopment_exactSlantAndSectorAngle() {
        // D=600, d=200, H=400, t=0 => R=300, r=100, diffR=200, L=sqrt(400^2+200^2)=447.21
        val out = EngineeringDispatcher.calculate(
            CalculatorId.CONE,
            mapOf("d_large" to "600", "d_small" to "200", "height" to "400", "thickness" to "0", "divisions" to "12"),
            "concentric", LengthUnit.MM, MaterialPreset.MILD_STEEL, "7850", 2
        )
        assertTrue(out is CalcOutput.Success)
        val data = (out as CalcOutput.Success).data
        val expectedL = sqrt(400.0 * 400.0 + 200.0 * 200.0)
        val slant = data.results.first { it.labelEn.contains("Slant") }.value.toDouble()
        assertEquals(expectedL, slant, 0.05)
        val expectedR1 = 300.0 * expectedL / 200.0
        val r1 = data.results.first { it.labelEn.contains("Outer Dev Radius") }.value.toDouble()
        assertEquals(expectedR1, r1, 0.1)
        val expectedTheta = 180.0 * 600.0 / expectedR1
        val theta = data.results.first { it.labelEn.contains("Sector Angle") }.value.toDouble()
        assertEquals(expectedTheta, theta, 0.1)
    }

    @Test
    fun frustumRejectsInvertedDiameters() {
        val out = EngineeringDispatcher.calculate(
            CalculatorId.FRUSTUM,
            mapOf("d_large" to "200", "d_small" to "400", "height" to "300"),
            "frustum", LengthUnit.MM, MaterialPreset.MILD_STEEL, "7850", 2
        )
        assertTrue(out is CalcOutput.Error)
    }

    @Test
    fun elbow90FourSegment_cutAngleIs15Deg() {
        val out = EngineeringDispatcher.calculate(
            CalculatorId.ELBOW,
            mapOf("od" to "200", "radius" to "300", "segments" to "4", "thickness" to "3"),
            "elbow_90", LengthUnit.MM, MaterialPreset.MILD_STEEL, "7850", 2
        )
        assertTrue(out is CalcOutput.Success)
        val data = (out as CalcOutput.Success).data
        val cutAngle = data.results.first { it.labelEn.contains("Miter Cut Angle") }.value.toDouble()
        assertEquals(15.0, cutAngle, 0.01)
    }

    @Test
    fun cylindricalTankCapacity_exactLitres() {
        // D=1000mm (1m), H=2000mm (2m) => V = pi * 0.5^2 * 2 = 1.5708 m3 = 1570.8 L
        val out = EngineeringDispatcher.calculate(
            CalculatorId.TANK,
            mapOf("dim_a" to "1000", "height" to "2000", "thickness" to "0"),
            "cyl_vert", LengthUnit.MM, MaterialPreset.MILD_STEEL, "7850", 2
        )
        assertTrue(out is CalcOutput.Success)
        val litres = (out as CalcOutput.Success).data.results.first { it.labelEn == "Water Capacity" }.value.toDouble()
        assertEquals(1570.8, litres, 0.2)
    }

    @Test
    fun measurementAdditionAndFractionalInches() {
        val entries = listOf(
            MeasurementEntryEntity(operator = "+", rawLabel = "1500 mm", valueMm = 1500.0),
            MeasurementEntryEntity(operator = "+", rawLabel = "900 mm", valueMm = 900.0)
        )
        val total = calculateRunningTotalMm(entries)
        assertEquals(2400.0, total, 1e-6)
        assertEquals("1 1/2\"", UnitMath.formatFractionalInches(38.1, 16))
        assertTrue(UnitMath.formatFeetInchesFraction(304.8, 16).startsWith("1'"))
    }

    @Test
    fun unitConversions_metricImperialAndTemp() {
        val lenIn = ConversionEngine.convert(
            25.4, ConvCategory.LENGTH,
            ConvCategory.LENGTH.units.first { it.code == "mm" },
            ConvCategory.LENGTH.units.first { it.code == "in" }
        )
        assertEquals(1.0, lenIn, 1e-6)

        val tempF = ConversionEngine.convert(
            100.0, ConvCategory.TEMPERATURE,
            ConvCategory.TEMPERATURE.units.first { it.code == "°C" },
            ConvCategory.TEMPERATURE.units.first { it.code == "°F" }
        )
        assertEquals(212.0, tempF, 1e-6)
    }

    @Test
    fun allStandardCalculators_produceValidResultsWithDefaults() {
        CalculatorId.entries.filter { !it.isSpecialScreen }.forEach { id ->
            val cfg = EngineeringDispatcher.configFor(id)
            val mode = cfg.modes.firstOrNull()?.code ?: id.id
            val defaults = EngineeringDispatcher.defaultInputs(id, mode)
            val out = EngineeringDispatcher.calculate(id, defaults, mode, LengthUnit.MM, MaterialPreset.MILD_STEEL, "7850", 2)
            assertTrue("Calculator $id failed with defaults: $out", out is CalcOutput.Success)
            val s = (out as CalcOutput.Success).data
            assertTrue("Calculator $id returned no results", s.results.isNotEmpty())
            assertNotNull("Calculator $id missing drawingSpec", s.drawingSpec)
            assertTrue(s.steps.all { it.formula.isNotBlank() })
            assertTrue(abs(s.densityKgM3 - 7850.0) < 0.01 || !cfg.showMaterial)
        }
    }
}
