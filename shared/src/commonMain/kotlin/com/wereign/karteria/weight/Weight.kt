package com.wereign.karteria.weight

import kotlin.jvm.JvmInline
import kotlin.math.roundToLong

/**
 * [kilogramsPerUnit] uses the exact international definition of the pound.
 *
 * The constant names are saved in the database, so never rename them.
 */
enum class WeightUnit(val symbol: String, val kilogramsPerUnit: Double) {
    Kilograms("kg", 1.0),
    Pounds("lb", 0.45359237),
}

/**
 * A weight, always held in kilograms at full precision.
 *
 * The unit only matters when a weight is typed or shown, so switching units never changes a saved
 * weight. Rounding happens on display only: rounding the stored value would make 135 lb drift.
 */
@JvmInline
value class Weight(val kilograms: Double) {
    init {
        require(kilograms.isFinite() && kilograms >= 0.0) { "Not a valid weight: $kilograms kg" }
    }

    /** The number to show in [unit], without the symbol: at most two decimals, no trailing zeros. */
    fun format(unit: WeightUnit): String {
        val hundredths = (kilograms / unit.kilogramsPerUnit * 100).roundToLong()
        val whole = hundredths / 100
        val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
        return if (fraction.isEmpty()) "$whole" else "$whole.$fraction"
    }

    companion object {
        // Two decimals is also what format() shows, so anything accepted reads back as typed.
        private val typedWeight = Regex("""[0-9]{1,5}([.,][0-9]{0,2})?|[.,][0-9]{1,2}""")

        fun of(amount: Double, unit: WeightUnit) = Weight(amount * unit.kilogramsPerUnit)

        /**
         * Reads what someone typed in a weight field showing [unit], or returns null if it isn't a
         * weight. Accepts a point or a comma as the decimal mark, and unfinished input such as "62.".
         */
        fun parse(text: String, unit: WeightUnit): Weight? {
            val trimmed = text.trim()
            if (!typedWeight.matches(trimmed)) return null
            return of("0${trimmed.replace(',', '.')}".toDouble(), unit)
        }
    }
}
