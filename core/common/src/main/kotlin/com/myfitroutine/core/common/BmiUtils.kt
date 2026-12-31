package com.myfitroutine.core.common

import kotlin.math.pow
import kotlin.math.roundToInt

enum class WeightUnit(val label: String) { KG("kg"), LBS("lbs") }
enum class HeightUnit(val label: String) { CM("cm"), FT_IN("ft / in") }

enum class Gender(val key: String, val label: String) {
    MALE("male", "Male"),
    FEMALE("female", "Female");

    companion object {
        fun fromKey(raw: String?): Gender? = entries.firstOrNull {
            it.key.equals(raw?.trim(), ignoreCase = true) || it.label.equals(raw?.trim(), ignoreCase = true)
        }
    }
}

data class BmiAssessment(
    val bmi: Double,
    val gender: Gender?,
    val category: BmiCategory,
    val isGood: Boolean,
    val verdictBadge: String,
    val verdictText: String,
    val advice: String,
    val estimatedBodyFatPercent: Double? = null
)

enum class BmiCategory(
    val label: String,
    val advice: String
) {
    UNDERWEIGHT(
        label = "Underweight",
        advice = "Focus on a slight calorie surplus, protein-rich meals, and progressive strength training."
    ),
    NORMAL(
        label = "Healthy Weight",
        advice = "Great range! Maintain consistency with your split, recovery, and balanced nutrition."
    ),
    OVERWEIGHT(
        label = "Overweight",
        advice = "Pair strength training with regular cardio/boxing sessions and a mild calorie deficit."
    ),
    OBESE(
        label = "Obese",
        advice = "Start with sustainable daily activity, low-impact boxing/cardio, and consult a healthcare professional."
    )
}

object BmiUtils {
    const val KG_TO_LBS = 2.20462262185
    const val LBS_TO_KG = 0.45359237
    const val INCH_TO_CM = 2.54

    fun kgToLbs(kg: Double): Double = kg * KG_TO_LBS
    fun lbsToKg(lbs: Double): Double = lbs * LBS_TO_KG

    fun cmToFeetInches(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / INCH_TO_CM).roundToInt()
        val feet = totalInches / 12
        val inches = totalInches % 12
        return feet to inches
    }

    fun feetInchesToCm(feet: Int, inches: Double): Double = (feet * 12.0 + inches) * INCH_TO_CM

    fun calculateBmi(weightKg: Double?, heightCm: Double?): Double? {
        if (weightKg == null || heightCm == null) return null
        if (weightKg < 20.0 || weightKg > 400.0) return null
        if (heightCm < 90.0 || heightCm > 260.0) return null
        val heightMeters = heightCm / 100.0
        val raw = weightKg / heightMeters.pow(2)
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun categorize(bmi: Double): BmiCategory = when {
        bmi < 18.5 -> BmiCategory.UNDERWEIGHT
        bmi < 25.0 -> BmiCategory.NORMAL
        bmi < 30.0 -> BmiCategory.OVERWEIGHT
        else -> BmiCategory.OBESE
    }

    /**
     * Gender-aware BMI & body-composition assessment.
     * Note: Standard BMI uses weight/height²; healthy fitness upper bound is
     * 24.9 for Male and 24.0 for Female, and Deurenberg body-fat estimation
     * adjusts directly for biological sex and age when provided.
     */
    fun evaluateForGender(bmi: Double, gender: Gender?, age: Int? = null): BmiAssessment {
        val healthyMax = if (gender == Gender.FEMALE) 24.0 else 24.9
        val category = when {
            bmi < 18.5 -> BmiCategory.UNDERWEIGHT
            bmi <= healthyMax -> BmiCategory.NORMAL
            bmi < 30.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESE
        }
        val isGood = category == BmiCategory.NORMAL

        val verdictBadge = when (category) {
            BmiCategory.NORMAL -> "GOOD"
            BmiCategory.UNDERWEIGHT -> "NOT IDEAL"
            BmiCategory.OVERWEIGHT -> "SLIGHTLY HIGH"
            BmiCategory.OBESE -> "HIGH BMI"
        }

        val verdictText = when (category) {
            BmiCategory.NORMAL -> if (gender != null) "Good — Healthy range for ${gender.label}" else "Good — Healthy BMI range"
            BmiCategory.UNDERWEIGHT -> "Not ideal — Below healthy weight range"
            BmiCategory.OVERWEIGHT -> "Not ideal — Above healthy weight range"
            BmiCategory.OBESE -> "Not good — High BMI, consider a structured plan"
        }

        val advice = when (category) {
            BmiCategory.UNDERWEIGHT -> when (gender) {
                Gender.MALE -> "Focus on a steady calorie surplus, high protein, and compound lifts to build lean mass."
                Gender.FEMALE -> "Add nutrient-dense calories, adequate protein, and strength training to build healthy tone and energy."
                null -> category.advice
            }
            BmiCategory.NORMAL -> when (gender) {
                Gender.MALE -> "Your BMI is in a healthy zone for men. Keep building strength and tracking weekly progress."
                Gender.FEMALE -> "Your BMI is in a healthy zone for women. Maintain consistent workouts, recovery, and balanced nutrition."
                null -> category.advice
            }
            BmiCategory.OVERWEIGHT -> when (gender) {
                Gender.MALE -> "Slightly above ideal — pair resistance training with boxing/cardio and a mild deficit. Note: very muscular men can read slightly high."
                Gender.FEMALE -> "Slightly above the ideal female fitness range (18.5–24.0). Combine strength training, cardio, and steady nutrition."
                null -> category.advice
            }
            BmiCategory.OBESE -> "High BMI carries extra health strain. Start with consistent low-impact cardio, strength training, and consult a professional if needed."
        }

        val estimatedBf = if (gender != null && age != null && age in 15..100) {
            val sexFlag = if (gender == Gender.MALE) 1.0 else 0.0
            val rawBf = 1.20 * bmi + 0.23 * age - 10.8 * sexFlag - 5.4
            ((rawBf.coerceIn(3.0, 60.0)) * 10.0).roundToInt() / 10.0
        } else null

        return BmiAssessment(
            bmi = bmi,
            gender = gender,
            category = category,
            isGood = isGood,
            verdictBadge = verdictBadge,
            verdictText = verdictText,
            advice = advice,
            estimatedBodyFatPercent = estimatedBf
        )
    }

    fun healthyWeightRangeKg(heightCm: Double, gender: Gender? = null): Pair<Double, Double> {
        val heightMeters = heightCm / 100.0
        val upperBmi = if (gender == Gender.FEMALE) 24.0 else 24.9
        val minKg = (18.5 * heightMeters.pow(2) * 10.0).roundToInt() / 10.0
        val maxKg = (upperBmi * heightMeters.pow(2) * 10.0).roundToInt() / 10.0
        return minKg to maxKg
    }

    fun formatWeight(weightKg: Double, unit: WeightUnit): String = when (unit) {
        WeightUnit.KG -> String.format("%.1f kg", weightKg)
        WeightUnit.LBS -> String.format("%.1f lbs", kgToLbs(weightKg))
    }

    fun formatHeight(heightCm: Double, unit: HeightUnit): String = when (unit) {
        HeightUnit.CM -> String.format("%.0f cm", heightCm)
        HeightUnit.FT_IN -> {
            val (ft, inches) = cmToFeetInches(heightCm)
            "${ft}' ${inches}\""
        }
    }

    fun gaugeFraction(bmi: Double): Float {
        // Maps BMI 15..38 cleanly onto 0f..1f for visual scale bars.
        return ((bmi - 15.0) / 23.0).toFloat().coerceIn(0f, 1f)
    }

    fun validateBodyMetrics(weightKg: Double?, heightCm: Double?): String? {
        if (weightKg == null || weightKg < 20.0 || weightKg > 400.0) {
            return "Enter a valid weight between 20 kg and 400 kg (44–882 lbs)."
        }
        if (heightCm == null || heightCm < 90.0 || heightCm > 260.0) {
            return "Enter a valid height between 90 cm and 260 cm (2'11\"–8'6\")."
        }
        return null
    }
}
