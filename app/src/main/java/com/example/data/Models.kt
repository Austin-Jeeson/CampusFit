package com.example.data

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

const val DEFAULT_DAILY_GOAL_MINUTES = 30
const val MIN_MINUTES = 1
const val MAX_MINUTES = 1440
const val WATER_INCREMENT_ML = 250

enum class ActivityType(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    WALKING(R.string.activity_walking, Icons.AutoMirrored.Outlined.DirectionsWalk),
    CYCLING(R.string.activity_cycling, Icons.AutoMirrored.Outlined.DirectionsBike),
    BADMINTON(R.string.activity_badminton, Icons.Outlined.SportsTennis),
    GYM(R.string.activity_gym, Icons.Outlined.FitnessCenter),
    OTHER(R.string.activity_other, Icons.Outlined.MoreHoriz);

    companion object {
        fun fromNameOrOther(name: String?): ActivityType =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}

data class ActivityEntry(
    val id: String,
    val dateKey: String,
    val type: ActivityType,
    val minutes: Int,
    val createdAtMillis: Long,
)

data class WaterEntry(
    val id: String,
    val dateKey: String,
    val amountMl: Int = WATER_INCREMENT_ML,
    val createdAtMillis: Long,
)

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    MALAYALAM("ml");

    fun toggled(): AppLanguage = when (this) {
        ENGLISH -> MALAYALAM
        MALAYALAM -> ENGLISH
    }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

data class CampusFitStoreState(
    val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val activities: List<ActivityEntry> = emptyList(),
    val waterEntries: List<WaterEntry> = emptyList(),
)

data class DaySummary(
    val dateKey: String,
    val isToday: Boolean,
    val activeMinutes: Int,
    val waterMl: Int,
    val activities: List<ActivityEntry>,
)

sealed interface MinutesValidationResult {
    data class Valid(val minutes: Int) : MinutesValidationResult
    data object Empty : MinutesValidationResult
    data object Invalid : MinutesValidationResult
}

/**
 * Accepts only positive whole integers from 1 to 1440 (no decimals, signs, or letters).
 */
fun parseValidMinutes(raw: String): MinutesValidationResult {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return MinutesValidationResult.Empty
    if (!trimmed.all { it.isDigit() }) return MinutesValidationResult.Invalid
    val value = trimmed.toIntOrNull() ?: return MinutesValidationResult.Invalid
    return if (value in MIN_MINUTES..MAX_MINUTES) {
        MinutesValidationResult.Valid(value)
    } else {
        MinutesValidationResult.Invalid
    }
}
