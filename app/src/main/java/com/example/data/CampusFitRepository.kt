package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores dated activity entries, water drinks, and the daily goal locally
 * using SharedPreferences and a single JSON payload.
 */
class CampusFitRepository(
    private val prefs: SharedPreferences,
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    fun loadState(): CampusFitStoreState {
        val rawJson = prefs.getString(KEY_STATE_JSON, null) ?: return CampusFitStoreState()
        return decodeState(rawJson)
    }

    fun saveState(state: CampusFitStoreState) {
        val encoded = encodeState(state)
        prefs.edit().putString(KEY_STATE_JSON, encoded).apply()
    }

    internal fun encodeState(state: CampusFitStoreState): String {
        val root = JSONObject()
        val safeGoal = state.dailyGoalMinutes.coerceIn(MIN_MINUTES, MAX_MINUTES)
        root.put(FIELD_GOAL, safeGoal)
        root.put(FIELD_LANGUAGE, state.language.code)

        val activitiesArray = JSONArray()
        state.activities.forEach { entry ->
            val obj = JSONObject()
                .put(FIELD_ID, entry.id)
                .put(FIELD_DATE_KEY, entry.dateKey)
                .put(FIELD_TYPE, entry.type.name)
                .put(FIELD_MINUTES, entry.minutes)
                .put(FIELD_CREATED_AT, entry.createdAtMillis)
            activitiesArray.put(obj)
        }
        root.put(FIELD_ACTIVITIES, activitiesArray)

        val waterArray = JSONArray()
        state.waterEntries.forEach { drink ->
            val obj = JSONObject()
                .put(FIELD_ID, drink.id)
                .put(FIELD_DATE_KEY, drink.dateKey)
                .put(FIELD_AMOUNT_ML, drink.amountMl)
                .put(FIELD_CREATED_AT, drink.createdAtMillis)
            waterArray.put(obj)
        }
        root.put(FIELD_WATER, waterArray)

        return root.toString()
    }

    internal fun decodeState(rawJson: String): CampusFitStoreState {
        return try {
            val root = JSONObject(rawJson)
            val goal = root.optInt(FIELD_GOAL, DEFAULT_DAILY_GOAL_MINUTES)
                .takeIf { it in MIN_MINUTES..MAX_MINUTES }
                ?: DEFAULT_DAILY_GOAL_MINUTES
            val language = AppLanguage.fromCode(root.optString(FIELD_LANGUAGE, AppLanguage.ENGLISH.code))

            val activities = mutableListOf<ActivityEntry>()
            val activitiesArray = root.optJSONArray(FIELD_ACTIVITIES) ?: JSONArray()
            for (i in 0 until activitiesArray.length()) {
                val obj = activitiesArray.optJSONObject(i) ?: continue
                val id = obj.optString(FIELD_ID)
                val dateKey = obj.optString(FIELD_DATE_KEY)
                val minutes = obj.optInt(FIELD_MINUTES, -1)
                if (id.isBlank() || dateKey.isBlank() || minutes !in MIN_MINUTES..MAX_MINUTES) {
                    continue
                }
                activities += ActivityEntry(
                    id = id,
                    dateKey = dateKey,
                    type = ActivityType.fromNameOrOther(obj.optString(FIELD_TYPE)),
                    minutes = minutes,
                    createdAtMillis = obj.optLong(FIELD_CREATED_AT, 0L),
                )
            }

            val waterEntries = mutableListOf<WaterEntry>()
            val waterArray = root.optJSONArray(FIELD_WATER) ?: JSONArray()
            for (i in 0 until waterArray.length()) {
                val obj = waterArray.optJSONObject(i) ?: continue
                val id = obj.optString(FIELD_ID)
                val dateKey = obj.optString(FIELD_DATE_KEY)
                val amountMl = obj.optInt(FIELD_AMOUNT_ML, WATER_INCREMENT_ML)
                if (id.isBlank() || dateKey.isBlank() || amountMl <= 0) {
                    continue
                }
                waterEntries += WaterEntry(
                    id = id,
                    dateKey = dateKey,
                    amountMl = amountMl,
                    createdAtMillis = obj.optLong(FIELD_CREATED_AT, 0L),
                )
            }

            CampusFitStoreState(
                dailyGoalMinutes = goal,
                language = language,
                activities = activities,
                waterEntries = waterEntries,
            )
        } catch (_: Exception) {
            CampusFitStoreState()
        }
    }

    companion object {
        const val PREFS_NAME = "campusfit_prefs"
        const val KEY_STATE_JSON = "campusfit_state_json"

        private const val FIELD_GOAL = "dailyGoalMinutes"
        private const val FIELD_LANGUAGE = "languageCode"
        private const val FIELD_ACTIVITIES = "activities"
        private const val FIELD_WATER = "waterEntries"
        private const val FIELD_ID = "id"
        private const val FIELD_DATE_KEY = "dateKey"
        private const val FIELD_TYPE = "type"
        private const val FIELD_MINUTES = "minutes"
        private const val FIELD_AMOUNT_ML = "amountMl"
        private const val FIELD_CREATED_AT = "createdAtMillis"
    }
}
