package com.wereign.karteria.weight

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WeightTest {
    private fun hundredthsToText(hundredths: Int): String {
        val fraction = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
        return "${hundredths / 100}" + if (fraction.isEmpty()) "" else ".$fraction"
    }

    @Test
    fun poundIsStoredAsItsExactKilograms() {
        assertEquals(61.23496995, Weight.of(135.0, WeightUnit.Pounds).kilograms, absoluteTolerance = 1e-12)
        assertEquals("135", Weight.of(135.0, WeightUnit.Pounds).format(WeightUnit.Pounds))
    }

    @Test
    fun everyHundredthUpTo2000ReadsBackAsTyped() {
        for (unit in WeightUnit.entries) {
            for (hundredths in 0..200_000) {
                val typed = hundredthsToText(hundredths)
                val weight = assertNotNull(Weight.parse(typed, unit), "$typed ${unit.symbol}")
                assertEquals(typed, weight.format(unit), "$typed ${unit.symbol}")
            }
        }
    }

    @Test
    fun quarterStepsReadBackUpToTheLargestAcceptedWeight() {
        for (unit in WeightUnit.entries) {
            for (hundredths in 0..9_999_975 step 25) {
                val typed = hundredthsToText(hundredths)
                assertEquals(typed, Weight.parse(typed, unit)?.format(unit), "$typed ${unit.symbol}")
            }
        }
        assertEquals("99999.99", Weight.parse("99999.99", WeightUnit.Pounds)?.format(WeightUnit.Pounds))
    }

    @Test
    fun showingTheOtherUnitLeavesTheWeightUnchanged() {
        val weight = Weight.of(135.0, WeightUnit.Pounds)
        val saved = weight.kilograms
        repeat(100) {
            assertEquals("61.23", weight.format(WeightUnit.Kilograms))
            assertEquals("135", weight.format(WeightUnit.Pounds))
        }
        assertEquals(saved.toBits(), weight.kilograms.toBits())
    }

    @Test
    fun formatsWithoutTrailingZeros() {
        fun kg(amount: Double) = Weight(amount).format(WeightUnit.Kilograms)
        assertEquals("0", kg(0.0))
        assertEquals("60", kg(60.0))
        assertEquals("100", kg(100.0))
        assertEquals("62.5", kg(62.5))
        assertEquals("1.25", kg(1.25))
        assertEquals("0.05", kg(0.05))
        assertEquals("132.28", Weight(60.0).format(WeightUnit.Pounds))
    }

    @Test
    fun parsesWhatSomeoneMightType() {
        fun kg(text: String) = Weight.parse(text, WeightUnit.Kilograms)?.kilograms
        assertEquals(60.0, kg("60"))
        assertEquals(62.5, kg(" 62.5 "))
        assertEquals(62.5, kg("62,5"))
        assertEquals(62.5, kg("62.50"))
        assertEquals(62.0, kg("62."))
        assertEquals(0.5, kg(".5"))
        assertEquals(7.0, kg("007"))
        assertEquals(0.0, kg("0"))
    }

    @Test
    fun rejectsWhatIsNotAWeight() {
        val inputs = listOf(
            "", " ", ".", ",", "-5", "+5", "abc", "60kg", "6 0", "1.2.3", "1,000", "1.255", "1e3", "NaN", "Infinity", "100000",
        )
        for (input in inputs) assertNull(Weight.parse(input, WeightUnit.Kilograms), "\"$input\"")
    }

    @Test
    fun rejectsImpossibleWeights() {
        for (kilograms in listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { Weight(kilograms) }
        }
    }
}
