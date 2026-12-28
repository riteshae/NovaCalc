package com.example.core.math

import java.math.BigDecimal
import java.math.MathContext

enum class UnitCategory(val label: String) {
    LENGTH("Length"),
    AREA("Area"),
    VOLUME("Volume"),
    MASS("Mass"),
    TEMPERATURE("Temperature"),
    SPEED("Speed"),
    TIME("Time"),
    STORAGE("Storage"),
    ENERGY("Energy"),
    PRESSURE("Pressure"),
    ANGLE("Angles"),
    FUEL("Fuel Econ")
}

data class UnitDef(
    val id: String,
    val name: String,
    val symbol: String,
    val toBaseFactor: BigDecimal
)

/**
 * 100% offline bundled static conversion tables for all 12 categories.
 */
object UnitConverterData {

    private val MC = MathContext.DECIMAL128

    fun unitsFor(category: UnitCategory): List<UnitDef> = when (category) {
        UnitCategory.LENGTH -> listOf(
            UnitDef("mm", "Millimeter", "mm", BigDecimal("0.001")),
            UnitDef("cm", "Centimeter", "cm", BigDecimal("0.01")),
            UnitDef("m", "Meter", "m", BigDecimal.ONE),
            UnitDef("km", "Kilometer", "km", BigDecimal("1000")),
            UnitDef("in", "Inch", "in", BigDecimal("0.0254")),
            UnitDef("ft", "Foot", "ft", BigDecimal("0.3048")),
            UnitDef("yd", "Yard", "yd", BigDecimal("0.9144")),
            UnitDef("mi", "Mile", "mi", BigDecimal("1609.344")),
            UnitDef("nmi", "Nautical Mile", "nmi", BigDecimal("1852"))
        )
        UnitCategory.AREA -> listOf(
            UnitDef("mm2", "Square mm", "mm²", BigDecimal("0.000001")),
            UnitDef("cm2", "Square cm", "cm²", BigDecimal("0.0001")),
            UnitDef("m2", "Square Meter", "m²", BigDecimal.ONE),
            UnitDef("ha", "Hectare", "ha", BigDecimal("10000")),
            UnitDef("km2", "Square km", "km²", BigDecimal("1000000")),
            UnitDef("in2", "Square Inch", "in²", BigDecimal("0.00064516")),
            UnitDef("ft2", "Square Foot", "ft²", BigDecimal("0.09290304")),
            UnitDef("yd2", "Square Yard", "yd²", BigDecimal("0.83612736")),
            UnitDef("acre", "Acre", "ac", BigDecimal("4046.8564224"))
        )
        UnitCategory.VOLUME -> listOf(
            UnitDef("ml", "Milliliter", "mL", BigDecimal("0.001")),
            UnitDef("l", "Liter", "L", BigDecimal.ONE),
            UnitDef("m3", "Cubic Meter", "m³", BigDecimal("1000")),
            UnitDef("tsp", "Teaspoon (US)", "tsp", BigDecimal("0.00492892159375")),
            UnitDef("tbsp", "Tablespoon (US)", "tbsp", BigDecimal("0.01478676478125")),
            UnitDef("floz", "Fluid oz (US)", "fl oz", BigDecimal("0.0295735295625")),
            UnitDef("cup", "Cup (US)", "cup", BigDecimal("0.2365882365")),
            UnitDef("pt", "Pint (US)", "pt", BigDecimal("0.473176473")),
            UnitDef("gal_us", "Gallon (US)", "gal", BigDecimal("3.785411784")),
            UnitDef("gal_uk", "Gallon (UK)", "gal UK", BigDecimal("4.54609"))
        )
        UnitCategory.MASS -> listOf(
            UnitDef("mg", "Milligram", "mg", BigDecimal("0.000001")),
            UnitDef("g", "Gram", "g", BigDecimal("0.001")),
            UnitDef("kg", "Kilogram", "kg", BigDecimal.ONE),
            UnitDef("t", "Metric Tonne", "t", BigDecimal("1000")),
            UnitDef("oz", "Ounce", "oz", BigDecimal("0.028349523125")),
            UnitDef("lb", "Pound", "lb", BigDecimal("0.45359237")),
            UnitDef("st", "Stone", "st", BigDecimal("6.35029318"))
        )
        UnitCategory.TEMPERATURE -> listOf(
            UnitDef("c", "Celsius", "°C", BigDecimal.ONE),
            UnitDef("f", "Fahrenheit", "°F", BigDecimal.ONE),
            UnitDef("k", "Kelvin", "K", BigDecimal.ONE)
        )
        UnitCategory.SPEED -> listOf(
            UnitDef("mps", "Meters/sec", "m/s", BigDecimal.ONE),
            UnitDef("kmh", "Kilometers/hr", "km/h", BigDecimal("0.2777777777777778")),
            UnitDef("mph", "Miles/hr", "mph", BigDecimal("0.44704")),
            UnitDef("knot", "Knot", "kn", BigDecimal("0.5144444444444444")),
            UnitDef("fps", "Feet/sec", "ft/s", BigDecimal("0.3048"))
        )
        UnitCategory.TIME -> listOf(
            UnitDef("ms", "Millisecond", "ms", BigDecimal("0.001")),
            UnitDef("s", "Second", "s", BigDecimal.ONE),
            UnitDef("min", "Minute", "min", BigDecimal("60")),
            UnitDef("h", "Hour", "hr", BigDecimal("3600")),
            UnitDef("d", "Day", "d", BigDecimal("86400")),
            UnitDef("wk", "Week", "wk", BigDecimal("604800")),
            UnitDef("yr", "Year (365d)", "yr", BigDecimal("31536000"))
        )
        UnitCategory.STORAGE -> listOf(
            UnitDef("bit", "Bit", "b", BigDecimal("0.125")),
            UnitDef("B", "Byte", "B", BigDecimal.ONE),
            UnitDef("KB", "Kilobyte (SI)", "KB", BigDecimal("1000")),
            UnitDef("KiB", "Kibibyte", "KiB", BigDecimal("1024")),
            UnitDef("MB", "Megabyte (SI)", "MB", BigDecimal("1000000")),
            UnitDef("MiB", "Mebibyte", "MiB", BigDecimal("1048576")),
            UnitDef("GB", "Gigabyte (SI)", "GB", BigDecimal("1000000000")),
            UnitDef("GiB", "Gibibyte", "GiB", BigDecimal("1073741824")),
            UnitDef("TB", "Terabyte (SI)", "TB", BigDecimal("1000000000000")),
            UnitDef("TiB", "Tebibyte", "TiB", BigDecimal("1099511627776"))
        )
        UnitCategory.ENERGY -> listOf(
            UnitDef("J", "Joule", "J", BigDecimal.ONE),
            UnitDef("kJ", "Kilojoule", "kJ", BigDecimal("1000")),
            UnitDef("cal", "Calorie (th)", "cal", BigDecimal("4.184")),
            UnitDef("kcal", "Kilocalorie", "kcal", BigDecimal("4184")),
            UnitDef("Wh", "Watt-hour", "Wh", BigDecimal("3600")),
            UnitDef("kWh", "Kilowatt-hour", "kWh", BigDecimal("3600000")),
            UnitDef("BTU", "BTU (IT)", "BTU", BigDecimal("1055.05585262"))
        )
        UnitCategory.PRESSURE -> listOf(
            UnitDef("Pa", "Pascal", "Pa", BigDecimal.ONE),
            UnitDef("kPa", "Kilopascal", "kPa", BigDecimal("1000")),
            UnitDef("bar", "Bar", "bar", BigDecimal("100000")),
            UnitDef("atm", "Atmosphere", "atm", BigDecimal("101325")),
            UnitDef("psi", "PSI", "psi", BigDecimal("6894.757293168")),
            UnitDef("mmHg", "mmHg (Torr)", "mmHg", BigDecimal("133.322387415"))
        )
        UnitCategory.ANGLE -> listOf(
            UnitDef("deg", "Degree", "°", BigDecimal.ONE),
            UnitDef("rad", "Radian", "rad", BigDecimal("57.29577951308232")),
            UnitDef("grad", "Gradian", "grad", BigDecimal("0.9")),
            UnitDef("arcmin", "Arcminute", "′", BigDecimal("0.016666666666666666")),
            UnitDef("arcsec", "Arcsecond", "″", BigDecimal("0.0002777777777777778")),
            UnitDef("turn", "Turn (Rev)", "rev", BigDecimal("360"))
        )
        UnitCategory.FUEL -> listOf(
            UnitDef("kml", "Kilometers / Liter", "km/L", BigDecimal.ONE),
            UnitDef("l100", "Liters / 100 km", "L/100km", BigDecimal.ONE),
            UnitDef("mpg_us", "MPG (US)", "mpg US", BigDecimal("0.425143707")),
            UnitDef("mpg_uk", "MPG (UK)", "mpg UK", BigDecimal("0.35400619"))
        )
    }

    fun convert(
        category: UnitCategory,
        value: BigDecimal,
        from: UnitDef,
        to: UnitDef
    ): BigDecimal? {
        if (from.id == to.id) return value
        return when (category) {
            UnitCategory.TEMPERATURE -> convertTemperature(value, from.id, to.id)
            UnitCategory.FUEL -> convertFuel(value, from.id, to.id)
            else -> {
                val base = value.multiply(from.toBaseFactor, MC)
                base.divide(to.toBaseFactor, MC)
            }
        }
    }

    private fun convertTemperature(value: BigDecimal, fromId: String, toId: String): BigDecimal {
        val nineFifths = BigDecimal("1.8")
        val thirtyTwo = BigDecimal("32")
        val offsetK = BigDecimal("273.15")

        val celsius = when (fromId) {
            "c" -> value
            "f" -> value.subtract(thirtyTwo, MC).divide(nineFifths, MC)
            "k" -> value.subtract(offsetK, MC)
            else -> value
        }
        return when (toId) {
            "c" -> celsius
            "f" -> celsius.multiply(nineFifths, MC).add(thirtyTwo, MC)
            "k" -> celsius.add(offsetK, MC)
            else -> celsius
        }
    }

    private fun convertFuel(value: BigDecimal, fromId: String, toId: String): BigDecimal? {
        if (value <= BigDecimal.ZERO) return null
        // Convert to km/L as base
        val kmPerL = when (fromId) {
            "kml" -> value
            "l100" -> BigDecimal("100").divide(value, MC)
            "mpg_us" -> value.multiply(BigDecimal("0.425143707"), MC)
            "mpg_uk" -> value.multiply(BigDecimal("0.35400619"), MC)
            else -> value
        }
        return when (toId) {
            "kml" -> kmPerL
            "l100" -> BigDecimal("100").divide(kmPerL, MC)
            "mpg_us" -> kmPerL.divide(BigDecimal("0.425143707"), MC)
            "mpg_uk" -> kmPerL.divide(BigDecimal("0.35400619"), MC)
            else -> kmPerL
        }
    }
}
