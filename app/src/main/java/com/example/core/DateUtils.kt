package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val DATE_FORMAT_THREAD_LOCAL = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
}

private val TIME_FORMAT_THREAD_LOCAL = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("hh:mm a", Locale.US)
}

private val SHORT_DATE_THREAD_LOCAL = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM", Locale.US)
}

fun todayDateKey(): String = DATE_FORMAT_THREAD_LOCAL.get()!!.format(Date())

fun currentTimeLabel(): String = TIME_FORMAT_THREAD_LOCAL.get()!!.format(Date())

fun dateKeyOffsetDays(daysOffset: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, daysOffset)
    return DATE_FORMAT_THREAD_LOCAL.get()!!.format(cal.time)
}

fun addDaysToDateKey(baseDateKey: String, days: Int): String {
    val fmt = DATE_FORMAT_THREAD_LOCAL.get()!!
    val parsed = try { fmt.parse(baseDateKey) } catch (_: Exception) { null } ?: Date()
    val cal = Calendar.getInstance()
    cal.time = parsed
    cal.add(Calendar.DAY_OF_YEAR, days)
    return fmt.format(cal.time)
}

fun daysUntilDateKey(expiryDateKey: String): Int? {
    if (expiryDateKey.length != 10) return null
    val fmt = DATE_FORMAT_THREAD_LOCAL.get()!!
    val expiry = try { fmt.parse(expiryDateKey) } catch (_: Exception) { return null } ?: return null
    val today = try { fmt.parse(todayDateKey()) } catch (_: Exception) { return null } ?: return null
    val diffMs = expiry.time - today.time
    return (diffMs / (1000L * 60L * 60L * 24L)).toInt()
}

fun shortDayLabel(dateKey: String): String {
    val fmt = DATE_FORMAT_THREAD_LOCAL.get()!!
    val parsed = try { fmt.parse(dateKey) } catch (_: Exception) { return dateKey } ?: return dateKey
    return SHORT_DATE_THREAD_LOCAL.get()!!.format(parsed)
}

fun formatInr(amount: Int): String {
    val nf = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    return "₹${nf.format(amount)}"
}

fun generateReceiptNo(): String {
    val suffix = (System.currentTimeMillis() % 100000L).toString().padStart(5, '0')
    return "VS-$suffix"
}

fun generateJoinCode(gymName: String): String {
    val prefix = gymName.uppercase(Locale.US)
        .filter { it in 'A'..'Z' }
        .take(4)
        .ifEmpty { "GYM" }
    val digits = ((System.currentTimeMillis() % 9000L) + 1000L).toString()
    return "$prefix$digits"
}

data class CalculatedTargets(
    val proteinTargetG: Int,
    val calorieTargetKcal: Int,
    val waterTargetMl: Int
)

/**
 * Transparent Mifflin-St Jeor based daily target calculator.
 * Users can adjust every target manually at any time.
 */
fun calculateFitnessTargets(
    age: Int,
    heightCm: Double,
    weightKg: Double,
    activityLevel: String,
    fitnessGoal: String
): CalculatedTargets {
    val safeWeight = weightKg.coerceIn(30.0, 220.0)
    val safeHeight = heightCm.coerceIn(120.0, 230.0)
    val safeAge = age.coerceIn(14, 95)

    // Neutral BMR baseline
    val bmr = 10.0 * safeWeight + 6.25 * safeHeight - 5.0 * safeAge + 5.0
    val multiplier = when (activityLevel) {
        "SEDENTARY" -> 1.2
        "LIGHT" -> 1.375
        "MODERATE" -> 1.55
        "ACTIVE" -> 1.725
        "ATHLETE" -> 1.9
        else -> 1.55
    }
    val tdee = bmr * multiplier
    val goalDelta = when (fitnessGoal) {
        "FAT_LOSS" -> -350.0
        "MUSCLE_GAIN" -> 280.0
        "STRENGTH" -> 200.0
        else -> 0.0
    }
    val proteinPerKg = when (fitnessGoal) {
        "MUSCLE_GAIN" -> 1.9
        "STRENGTH" -> 1.8
        "FAT_LOSS" -> 1.8
        else -> 1.4
    }
    val calories = (tdee + goalDelta).roundToInt().coerceIn(1200, 5000)
    val protein = (safeWeight * proteinPerKg).roundToInt().coerceIn(45, 280)
    val water = (safeWeight * 35.0).roundToInt().coerceIn(1800, 5500)
    return CalculatedTargets(protein, calories, water)
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
