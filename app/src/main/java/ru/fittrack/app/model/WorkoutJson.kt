package ru.fittrack.app.model

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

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

/**
 * Десериализация НЕ создаёт новые идентификаторы.
 * Если в записи отсутствует корректный UUID, запись повреждена и пропускается.
 */
object WorkoutJson {
    fun parse(json: JSONObject): Workout? = runCatching {
        val uid = (json.opt("uid") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: return null

        // UUID.fromString умеет принимать некоторые сокращённые формы в отдельных JDK.
        // Сравнение с канонической записью дополнительно исключает такие значения.
        val parsedUid = UUID.fromString(uid)
        if (!parsedUid.toString().equals(uid, ignoreCase = true)) return null

        val title = (json.opt("title") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: return null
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
