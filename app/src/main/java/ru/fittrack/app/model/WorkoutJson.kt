package ru.fittrack.app.model

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/** Отдельный JSON-формат для файлового хранилища из ДЗ 1/6. */
val Workout.json: JSONObject
    get() = JSONObject().apply {
        put("uid", uid)
        put("title", title)
        if (type != WorkoutType.CARDIO) put("type", type.name)
        if (colorArgb != 0xFFFFFFFF.toInt()) put("colorArgb", colorArgb)
        put("isDone", isDone)
        put("createdAt", createdAt.toString())
        put("changedAt", changedAt.toString())
        scheduledAt?.let {
            put("scheduledAtMillis", it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        }
    }

/** Никаких новых ID при разборе повреждённых существующих записей. */
object WorkoutJson {
    fun parse(json: JSONObject): Workout? {
        return try {
        val uid = (json.opt("uid") as? String) ?: return null
        UUID.fromString(uid)
        val title = (json.opt("title") as? String)?.takeIf(String::isNotBlank) ?: return null
        val typeRaw = when (val raw = json.opt("type")) {
            null, JSONObject.NULL -> WorkoutType.CARDIO.name // совместимость с ДЗ 1
            is String -> raw
            else -> return null
        }
        val type = WorkoutType.valueOf(typeRaw)
        val color = when (val raw = json.opt("colorArgb")) {
            null, JSONObject.NULL -> 0xFFFFFFFF.toInt()
            is Int -> raw
            else -> return null
        }
        val done = when (val raw = json.opt("isDone")) {
            null, JSONObject.NULL -> false
            is Boolean -> raw
            else -> return null
        }
        val schedule = when (val raw = json.opt("scheduledAtMillis")) {
            null, JSONObject.NULL -> null
            is Number -> LocalDateTime.ofInstant(Instant.ofEpochMilli(raw.toLong()), ZoneId.systemDefault())
            else -> return null
        }
        val created = when (val raw = json.opt("createdAt")) {
            null, JSONObject.NULL -> Instant.EPOCH // старый формат файла
            is String -> Instant.parse(raw)
            else -> return null
        }
        val changed = when (val raw = json.opt("changedAt")) {
            null, JSONObject.NULL -> created
            is String -> Instant.parse(raw)
            else -> return null
        }
        Workout(title, type, uid, color, schedule, done, created, changed)
        } catch (_: Exception) {
            null
        }
    }
}
