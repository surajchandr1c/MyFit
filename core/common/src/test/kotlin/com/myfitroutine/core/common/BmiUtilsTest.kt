package com.myfitroutine.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BmiUtilsTest {

    @Test
    fun unitConversions_roundTripAccurately() {
        val kg = 75.0
        val lbs = BmiUtils.kgToLbs(kg)
        assertEquals(165.35, lbs, 0.05)
        assertEquals(kg, BmiUtils.lbsToKg(lbs), 0.01)

        val cm = BmiUtils.feetInchesToCm(5, 10.0)
        assertEquals(177.8, cm, 0.01)
        val (ft, inches) = BmiUtils.cmToFeetInches(cm)
        assertEquals(5, ft)
        assertEquals(10, inches)
    }

    @Test
    fun calculateBmi_andCategorize_matchStandardRanges() {
        assertEquals(17.0, BmiUtils.calculateBmi(52.0, 175.0)!!, 0.1)
        assertEquals(BmiCategory.UNDERWEIGHT, BmiUtils.categorize(17.0))

        assertEquals(22.9, BmiUtils.calculateBmi(70.0, 175.0)!!, 0.1)
        assertEquals(BmiCategory.NORMAL, BmiUtils.categorize(22.9))

        assertEquals(27.8, BmiUtils.calculateBmi(85.0, 175.0)!!, 0.1)
        assertEquals(BmiCategory.OVERWEIGHT, BmiUtils.categorize(27.8))

        assertEquals(32.7, BmiUtils.calculateBmi(100.0, 175.0)!!, 0.1)
        assertEquals(BmiCategory.OBESE, BmiUtils.categorize(32.7))
    }

    @Test
    fun validateBodyMetrics_rejectsOutOfRangeValues() {
        assertNotNull(BmiUtils.validateBodyMetrics(null, 175.0))
        assertNotNull(BmiUtils.validateBodyMetrics(5.0, 175.0))
        assertNotNull(BmiUtils.validateBodyMetrics(70.0, 40.0))
        assertNull(BmiUtils.validateBodyMetrics(70.0, 175.0))
        assertNull(BmiUtils.calculateBmi(0.0, 175.0))
    }

    @Test
    fun evaluateForGender_appliesGenderRangesAndVerdictAndBodyFat() {
        val maleGood = BmiUtils.evaluateForGender(24.5, Gender.MALE, age = 25)
        assertEquals(true, maleGood.isGood)
        assertEquals("GOOD", maleGood.verdictBadge)
        assertNotNull(maleGood.estimatedBodyFatPercent)

        // 24.5 is above the tighter female fitness upper bound (24.0)
        val femaleHigh = BmiUtils.evaluateForGender(24.5, Gender.FEMALE, age = 25)
        assertEquals(false, femaleHigh.isGood)
        assertEquals("SLIGHTLY HIGH", femaleHigh.verdictBadge)
        assertNotNull(femaleHigh.estimatedBodyFatPercent)
        // For same BMI & age, female estimated BF% is higher than male (~10.8 pts)
        assertEquals(10.8, femaleHigh.estimatedBodyFatPercent!! - maleGood.estimatedBodyFatPercent!!, 0.2)

        val femaleGood = BmiUtils.evaluateForGender(22.0, Gender.FEMALE, age = 25)
        assertEquals(true, femaleGood.isGood)
        assertEquals("GOOD", femaleGood.verdictBadge)
    }
}
