package ru.fittrack.app.data.remote

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Сетевой DTO, НЕ аннотируем RoomEntity или доменную модель. */
data class StorageObjectDto(
    @SerializedName("id") val id: String,
    @SerializedName("payload") val payload: JsonElement,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("changed_at") val changedAt: Long,
    @SerializedName("last_updated_by") val lastUpdatedBy: String
)

data class ObjectsResponseDto(
    @SerializedName("objects") val objects: List<StorageObjectDto>,
    @SerializedName("revision") val revision: Long
)

data class ObjectResponseDto(
    @SerializedName("object") val item: StorageObjectDto,
    @SerializedName("revision") val revision: Long
)

interface CourseBackend {
    @GET("objects") suspend fun list(): ObjectsResponseDto
    @POST("objects") suspend fun create(
        @Header("X-Last-Known-Revision") revision: Long,
        @Body item: StorageObjectDto
    ): ObjectResponseDto
    @PUT("objects/{id}") suspend fun update(
        @Path("id") id: String,
        @Header("X-Last-Known-Revision") revision: Long,
        @Body item: StorageObjectDto
    ): ObjectResponseDto
    @DELETE("objects/{id}") suspend fun remove(
        @Path("id") id: String,
        @Header("X-Last-Known-Revision") revision: Long
    ): ObjectResponseDto
}

/** Схема payload — наш собственный сетевой контракт. */
private const val SCHEMA = "fittrack.workout.v1"

fun Workout.toNetworkDto(deviceId: String): StorageObjectDto {
    val json = JsonObject().apply {
        addProperty("schema", SCHEMA)
        addProperty("title", title)
        addProperty("type", type.name)
        addProperty("colorArgb", colorArgb)
        addProperty("isDone", isDone)
        scheduledAt?.let { addProperty("scheduledAt", it.toString()) }
    }
    return StorageObjectDto(uid, json, createdAt.epochSecond, changedAt.epochSecond, deviceId)
}

/** null только для объектов *других* приложений того же API-пользователя. */
fun StorageObjectDto.toWorkoutOrNull(): Workout? {
    val payloadObject = payload.takeIf { it.isJsonObject }?.asJsonObject
        ?: throw IllegalArgumentException("Payload must be an object")
    val kind = payloadObject.get("schema")?.let { if (it.isJsonPrimitive && it.asJsonPrimitive.isString) it.asString else null }
    if (kind != SCHEMA) return null
    UUID.fromString(id) // При повреждённом ID не генерируем новый.
    fun string(key: String): String {
        val element = payloadObject.get(key) ?: error("Missing $key")
        require(element.isJsonPrimitive && element.asJsonPrimitive.isString) { "Expected string: $key" }
        return element.asString
    }
    fun boolean(key: String): Boolean {
        val element = payloadObject.get(key) ?: error("Missing $key")
        require(element.isJsonPrimitive && element.asJsonPrimitive.isBoolean) { "Expected boolean: $key" }
        return element.asBoolean
    }
    fun int(key: String): Int {
        val element = payloadObject.get(key) ?: error("Missing $key")
        require(element.isJsonPrimitive && element.asJsonPrimitive.isNumber) { "Expected number: $key" }
        return element.asInt
    }
    val scheduledAtValue = payloadObject.get("scheduledAt")?.let {
        if (it.isJsonNull) null else {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isString) { "Invalid scheduledAt" }
            LocalDateTime.parse(it.asString)
        }
    }
    return Workout(
        uid = id,
        title = string("title").also { require(it.isNotBlank()) },
        type = WorkoutType.valueOf(string("type")),
        colorArgb = int("colorArgb"),
        scheduledAt = scheduledAtValue,
        isDone = boolean("isDone"),
        createdAt = Instant.ofEpochSecond(createdAt),
        changedAt = Instant.ofEpochSecond(changedAt)
    )
}

/** Реальный Retrofit + перехватчик Bearer; без токена сетевой компонент не создаётся. */
class RetrofitWorkoutApi(token: String) {
    private val httpClient = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
            chain.proceed(request)
        })
        .build()

    val backend: CourseBackend = Retrofit.Builder()
        .baseUrl("https://hive.mrdekk.ru/todo/")
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(CourseBackend::class.java)
}
