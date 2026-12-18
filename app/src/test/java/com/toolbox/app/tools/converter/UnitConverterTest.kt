package com.toolbox.app.tools.converter

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConverterTest {
    private fun unit(categoryId: String, unitId: String): UnitDef {
        val category = UnitConverter.findCategory(categoryId)!!
        return category.units.first { it.id == unitId }
    }

    private fun assertConverts(categoryId: String, fromId: String, toId: String, input: Double, expected: Double) {
        val actual = UnitConverter.convert(input, unit(categoryId, fromId), unit(categoryId, toId))
        assertEquals(expected, actual, 1e-6)
    }

    @Test
    fun length_meterToFoot() {
        assertConverts("length", "m", "ft", 1.0, 3.280839895)
    }

    @Test
    fun length_kilometerToMile() {
        assertConverts("length", "km", "mi", 1.609344, 1.0)
    }

    @Test
    fun weight_kilogramToPound() {
        assertConverts("weight", "kg", "lb", 1.0, 2.2046226218)
    }

    @Test
    fun temperature_celsiusToFahrenheit() {
        assertConverts("temperature", "c", "f", 0.0, 32.0)
        assertConverts("temperature", "c", "f", 100.0, 212.0)
    }

    @Test
    fun temperature_fahrenheitToCelsius() {
        assertConverts("temperature", "f", "c", 32.0, 0.0)
        assertConverts("temperature", "f", "c", 212.0, 100.0)
    }

    @Test
    fun temperature_celsiusToKelvin() {
        assertConverts("temperature", "c", "k", 0.0, 273.15)
        assertConverts("temperature", "k", "c", 300.0, 26.85)
    }

    @Test
    fun area_hectareToSquareMeter() {
        assertConverts("area", "ha", "m2", 1.0, 10_000.0)
    }

    @Test
    fun volume_cubicMeterToLiter() {
        assertConverts("volume", "m3", "l", 1.0, 1000.0)
    }

    @Test
    fun data_gigabyteToMegabyte() {
        assertConverts("data", "gb", "mb", 1.0, 1024.0)
        assertConverts("data", "mb", "b", 1.0, 1_048_576.0)
    }

    @Test
    fun convert_isReversible() {
        val m = unit("length", "m")
        val mi = unit("length", "mi")
        val converted = UnitConverter.convert(42.0, m, mi)
        assertEquals(42.0, UnitConverter.convert(converted, mi, m), 1e-9)
    }

    @Test
    fun formatNumber_removesFloatingPointNoise() {
        assertEquals("0.3", UnitConverter.formatNumber(0.1 + 0.2))
        assertEquals("100000000", UnitConverter.formatNumber(100_000_000.0))
        assertEquals("0", UnitConverter.formatNumber(0.0))
        assertEquals("-2.5", UnitConverter.formatNumber(-2.5))
    }

    @Test
    fun everyCategory_hasDefaultUnits() {
        UnitConverter.categories.forEach { category ->
            assert(category.units.any { it.id == category.defaultFromId })
            assert(category.units.any { it.id == category.defaultToId })
        }
    }
}
