package com.toolbox.app.tools.converter

import androidx.annotation.StringRes
import com.toolbox.app.R
import java.math.BigDecimal
import java.math.MathContext

data class UnitDef(
    val id: String,
    @StringRes val nameRes: Int,
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double,
)

class UnitCategory(
    val id: String,
    @StringRes val nameRes: Int,
    val units: List<UnitDef>,
    val defaultFromId: String,
    val defaultToId: String,
)

private fun linear(id: String, @StringRes nameRes: Int, factor: Double) = UnitDef(
    id = id,
    nameRes = nameRes,
    toBase = { it * factor },
    fromBase = { it / factor },
)

object UnitConverter {
    val categories: List<UnitCategory> = listOf(
        UnitCategory(
            id = "length",
            nameRes = R.string.converter_cat_length,
            units = listOf(
                linear("mm", R.string.unit_mm, 0.001),
                linear("cm", R.string.unit_cm, 0.01),
                linear("m", R.string.unit_m, 1.0),
                linear("km", R.string.unit_km, 1000.0),
                linear("in", R.string.unit_inch, 0.0254),
                linear("ft", R.string.unit_foot, 0.3048),
                linear("yd", R.string.unit_yard, 0.9144),
                linear("mi", R.string.unit_mile, 1609.344),
            ),
            defaultFromId = "m",
            defaultToId = "ft",
        ),
        UnitCategory(
            id = "weight",
            nameRes = R.string.converter_cat_weight,
            units = listOf(
                linear("mg", R.string.unit_mg, 0.000001),
                linear("g", R.string.unit_g, 0.001),
                linear("kg", R.string.unit_kg, 1.0),
                linear("t", R.string.unit_ton, 1000.0),
                linear("oz", R.string.unit_oz, 0.028349523125),
                linear("lb", R.string.unit_lb, 0.45359237),
            ),
            defaultFromId = "kg",
            defaultToId = "lb",
        ),
        UnitCategory(
            id = "temperature",
            nameRes = R.string.converter_cat_temperature,
            units = listOf(
                UnitDef("c", R.string.unit_celsius, { it }, { it }),
                UnitDef("f", R.string.unit_fahrenheit, { (it - 32.0) * 5.0 / 9.0 }, { it * 9.0 / 5.0 + 32.0 }),
                UnitDef("k", R.string.unit_kelvin, { it - 273.15 }, { it + 273.15 }),
            ),
            defaultFromId = "c",
            defaultToId = "f",
        ),
        UnitCategory(
            id = "area",
            nameRes = R.string.converter_cat_area,
            units = listOf(
                linear("cm2", R.string.unit_sq_cm, 0.0001),
                linear("m2", R.string.unit_sq_m, 1.0),
                linear("km2", R.string.unit_sq_km, 1_000_000.0),
                linear("ha", R.string.unit_hectare, 10_000.0),
                linear("acre", R.string.unit_acre, 4046.8564224),
                linear("ft2", R.string.unit_sq_ft, 0.09290304),
            ),
            defaultFromId = "m2",
            defaultToId = "ft2",
        ),
        UnitCategory(
            id = "volume",
            nameRes = R.string.converter_cat_volume,
            units = listOf(
                linear("ml", R.string.unit_ml, 0.001),
                linear("l", R.string.unit_l, 1.0),
                linear("m3", R.string.unit_cubic_m, 1000.0),
                linear("gal", R.string.unit_gallon, 3.785411784),
            ),
            defaultFromId = "l",
            defaultToId = "gal",
        ),
        UnitCategory(
            id = "data",
            nameRes = R.string.converter_cat_data,
            units = listOf(
                linear("b", R.string.unit_byte, 1.0),
                linear("kb", R.string.unit_kb, 1024.0),
                linear("mb", R.string.unit_mb, 1024.0 * 1024.0),
                linear("gb", R.string.unit_gb, 1024.0 * 1024.0 * 1024.0),
                linear("tb", R.string.unit_tb, 1024.0 * 1024.0 * 1024.0 * 1024.0),
            ),
            defaultFromId = "mb",
            defaultToId = "gb",
        ),
    )

    fun findCategory(id: String): UnitCategory? = categories.firstOrNull { it.id == id }

    fun convert(value: Double, from: UnitDef, to: UnitDef): Double = to.fromBase(from.toBase(value))

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return ""
        val rounded = BigDecimal.valueOf(value).round(MathContext(8))
        if (rounded.signum() == 0) return "0"
        return rounded.stripTrailingZeros().toPlainString()
    }
}
