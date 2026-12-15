package ru.fittrack.app.model

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Отдельный слой сериализации: модель Workout ничего не знает о JSON. */
val Workout.json: JSONObject
    get() = JSONObject().apply {
        put("uid", uid)
        put("title", title)
        put("isDone", isDone)
        if (type != WorkoutType.CARDIO) put("type", type.name)
        if (colorArgb != 0xFFFFFFFF.toInt()) put("colorArgb", colorArgb)
        scheduledAt?.let {
            put("scheduledAtMillis", it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        }
    }

/** Ошибочные JSON-записи пропускаются, остальные тренировки продолжают загружаться. */
object WorkoutJson {
    fun parse(json: JSONObject): Workout? = runCatching {
        val title = json.optString("title", "").takeIf { it.isNotBlank() } ?: return null
        val uid = json.optString("uid", "").ifBlank { java.util.UUID.randomUUID().toString() }
        val type = json.optString("type", WorkoutType.CARDIO.name).let(WorkoutType::valueOf)
        val date = if (json.has("scheduledAtMillis") && !json.isNull("scheduledAtMillis")) {
            LocalDateTime.ofInstant(
                Instant.ofEpochMilli(json.getLong("scheduledAtMillis")), ZoneId.systemDefault()
            )
        } else null
        Workout(
            title = title,
            type = type,
            uid = uid,
            colorArgb = json.optInt("colorArgb", 0xFFFFFFFF.toInt()),
            scheduledAt = date,
            isDone = json.optBoolean("isDone", false)
        )
    }.getOrNull()
}
