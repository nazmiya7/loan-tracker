package com.example.data

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class InterestRateChange(
    val effectiveDate: String,
    val ratePercent: Double
)

data class LoanSettings(
    val monthlyEmiAmount: Double = 21500.0,
    val annualRatePercent: Double = 8.1,
    val emiDueDayOfMonth: Int = 10,
    val previousEmiAmount: Double = 21500.0,
    val effectiveFromNextMonth: Boolean = true,
    val previousAnnualRatePercent: Double = 7.35,
    val rateEffectiveDate: String = "15 Dec 2026",
    val rateChanges: List<InterestRateChange> = defaultRateChanges()
) {
    companion object {
        fun defaultRateChanges(): List<InterestRateChange> = listOf(
            InterestRateChange("15 Oct 2026", 7.6),
            InterestRateChange("15 Dec 2026", 8.1)
        )

        fun parseDateTriple(dateStr: String): Triple<Int, Int, Int>? {
            val trimmed = dateStr.trim()
            if (trimmed.isEmpty()) return null
            val formats = listOf("dd MMM yyyy", "d MMM yyyy", "yyyy-MM-dd")
            for (pattern in formats) {
                try {
                    val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }
                    val parsed = sdf.parse(trimmed) ?: continue
                    val cal = Calendar.getInstance().apply { time = parsed }
                    return Triple(
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH) + 1,
                        cal.get(Calendar.DAY_OF_MONTH)
                    )
                } catch (_: Exception) {
                    // Try next format
                }
            }
            return null
        }

        fun dateKey(year: Int, monthOneBased: Int, day: Int): Int =
            year * 10000 + monthOneBased * 100 + day
    }

    /**
     * Parses [rateEffectiveDate] into Triple(year, monthOneBased, day), or null if blank/invalid.
     */
    fun parseRateEffectiveDate(): Triple<Int, Int, Int>? = parseDateTriple(rateEffectiveDate)

    private fun sortedRateEntries(): List<Pair<Int, Double>> {
        val entries = if (rateChanges.isNotEmpty()) {
            rateChanges.mapNotNull { change ->
                parseDateTriple(change.effectiveDate)?.let { (y, m, d) ->
                    dateKey(y, m, d) to change.ratePercent
                }
            }
        } else {
            listOfNotNull(
                parseDateTriple(rateEffectiveDate)?.let { (y, m, d) ->
                    dateKey(y, m, d) to annualRatePercent
                }
            )
        }
        return entries.sortedBy { it.first }
    }

    /**
     * Returns the applicable annual interest rate (%) on the given calendar date.
     */
    fun rateForDate(year: Int, monthOneBased: Int, day: Int): Double {
        val sorted = sortedRateEntries()
        if (sorted.isEmpty()) return annualRatePercent
        var active = if (previousAnnualRatePercent > 0.0) previousAnnualRatePercent else annualRatePercent
        val targetKey = dateKey(year, monthOneBased, day)
        for ((effKey, rate) in sorted) {
            if (targetKey >= effKey) {
                active = rate
            }
        }
        return active
    }

    /**
     * Returns all (day, newRate) transitions occurring on days 2..[totalDays] in the given month.
     */
    fun rateChangesInMonth(year: Int, monthOneBased: Int, totalDays: Int): List<Pair<Int, Double>> {
        val result = mutableListOf<Pair<Int, Double>>()
        for (d in 2..totalDays) {
            val prev = rateForDate(year, monthOneBased, d - 1)
            val curr = rateForDate(year, monthOneBased, d)
            if (kotlin.math.abs(curr - prev) > 1e-6) {
                result.add(d to curr)
            }
        }
        return result
    }
}

class LoanPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("loan_valuation_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_MONTHLY_EMI = "key_monthly_emi"
        private const val KEY_ANNUAL_RATE = "key_annual_rate"
        private const val KEY_EMI_DUE_DAY = "key_emi_due_day"
        private const val KEY_PREVIOUS_EMI = "key_previous_emi"
        private const val KEY_EFFECTIVE_FROM_NEXT_MONTH = "key_effective_from_next_month"
        private const val KEY_PREVIOUS_ANNUAL_RATE = "key_previous_annual_rate"
        private const val KEY_RATE_EFFECTIVE_DATE = "key_rate_effective_date"
        private const val KEY_RATE_CHANGES_LIST = "key_rate_changes_list"

        const val DEFAULT_EMI = 21500.0
        const val DEFAULT_RATE = 8.1
        const val DEFAULT_DUE_DAY = 10
        const val DEFAULT_PREVIOUS_EMI = 21500.0
        const val DEFAULT_EFFECTIVE_NEXT_MONTH = true
        const val DEFAULT_PREVIOUS_RATE = 7.35
        const val DEFAULT_RATE_EFFECTIVE_DATE = "15 Dec 2026"
    }

    private fun serializeRateChanges(list: List<InterestRateChange>): String =
        list.joinToString(";") { "${it.effectiveDate}|${it.ratePercent}" }

    private fun deserializeRateChanges(raw: String?): List<InterestRateChange> {
        if (raw.isNullOrBlank()) return LoanSettings.defaultRateChanges()
        val parsed = raw.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size == 2) {
                val d = parts[0].trim()
                val r = parts[1].trim().toDoubleOrNull()
                if (d.isNotEmpty() && r != null && r > 0.0) InterestRateChange(d, r) else null
            } else null
        }
        return parsed.ifEmpty { LoanSettings.defaultRateChanges() }
    }

    fun loadSettings(): LoanSettings {
        val hasRateChangesList = prefs.contains(KEY_RATE_CHANGES_LIST)
        val rawRate = prefs.getFloat(KEY_ANNUAL_RATE, DEFAULT_RATE.toFloat()).toDouble()
        val emi = prefs.getFloat(KEY_MONTHLY_EMI, DEFAULT_EMI.toFloat()).toDouble()
        val rateChanges = if (hasRateChangesList) {
            deserializeRateChanges(prefs.getString(KEY_RATE_CHANGES_LIST, null))
        } else {
            LoanSettings.defaultRateChanges()
        }
        val rate = if (!hasRateChangesList && (kotlin.math.abs(rawRate - 7.35) < 0.01 || kotlin.math.abs(rawRate - 7.6) < 0.01)) {
            DEFAULT_RATE
        } else {
            rawRate
        }
        val day = prefs.getInt(KEY_EMI_DUE_DAY, DEFAULT_DUE_DAY)
        val prevEmi = prefs.getFloat(KEY_PREVIOUS_EMI, DEFAULT_PREVIOUS_EMI.toFloat()).toDouble()
        val effectiveNext = prefs.getBoolean(KEY_EFFECTIVE_FROM_NEXT_MONTH, DEFAULT_EFFECTIVE_NEXT_MONTH)
        val prevRate = prefs.getFloat(KEY_PREVIOUS_ANNUAL_RATE, DEFAULT_PREVIOUS_RATE.toFloat()).toDouble()
        val rateEffDate = if (hasRateChangesList) {
            prefs.getString(KEY_RATE_EFFECTIVE_DATE, DEFAULT_RATE_EFFECTIVE_DATE) ?: DEFAULT_RATE_EFFECTIVE_DATE
        } else {
            DEFAULT_RATE_EFFECTIVE_DATE
        }

        return LoanSettings(
            monthlyEmiAmount = if (emi > 0.0) emi else DEFAULT_EMI,
            annualRatePercent = if (rate > 0.0) rate else DEFAULT_RATE,
            emiDueDayOfMonth = if (day in 1..28) day else DEFAULT_DUE_DAY,
            previousEmiAmount = if (prevEmi > 0.0) prevEmi else DEFAULT_PREVIOUS_EMI,
            effectiveFromNextMonth = effectiveNext,
            previousAnnualRatePercent = if (prevRate > 0.0) prevRate else DEFAULT_PREVIOUS_RATE,
            rateEffectiveDate = rateEffDate.ifBlank { DEFAULT_RATE_EFFECTIVE_DATE },
            rateChanges = rateChanges
        )
    }

    fun saveSettings(settings: LoanSettings) {
        prefs.edit()
            .putFloat(KEY_MONTHLY_EMI, settings.monthlyEmiAmount.toFloat())
            .putFloat(KEY_ANNUAL_RATE, settings.annualRatePercent.toFloat())
            .putInt(KEY_EMI_DUE_DAY, settings.emiDueDayOfMonth)
            .putFloat(KEY_PREVIOUS_EMI, settings.previousEmiAmount.toFloat())
            .putBoolean(KEY_EFFECTIVE_FROM_NEXT_MONTH, settings.effectiveFromNextMonth)
            .putFloat(KEY_PREVIOUS_ANNUAL_RATE, settings.previousAnnualRatePercent.toFloat())
            .putString(KEY_RATE_EFFECTIVE_DATE, settings.rateEffectiveDate)
            .putString(KEY_RATE_CHANGES_LIST, serializeRateChanges(settings.rateChanges))
            .apply()
    }

    fun resetToDefaults(): LoanSettings {
        prefs.edit().clear().apply()
        return LoanSettings()
    }
}

