package ru.fittrack.app.model

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class WorkoutJsonTest {

    @Test
    fun missingUidIsRejectedInsteadOfGeneratingANewOne() {
        val json = JSONObject().put("title", "Бег")
        assertNull(WorkoutJson.parse(json))
        assertNull(WorkoutJson.parse(json))
    }

    @Test
    fun blankOrMalformedUidIsRejected() {
        assertNull(WorkoutJson.parse(JSONObject().put("uid", "").put("title", "Бег")))
        assertNull(WorkoutJson.parse(JSONObject().put("uid", "not-a-uuid").put("title", "Бег")))
        assertNull(WorkoutJson.parse(JSONObject().put("uid", 123).put("title", "Бег")))
        assertNull(WorkoutJson.parse(JSONObject().put("uid", JSONObject.NULL).put("title", "Бег")))
    }

    @Test
    fun repeatedParsingPreservesOriginalUid() {
        val uid = UUID.randomUUID().toString()
        val json = JSONObject().put("uid", uid).put("title", "Плавание")

        val first = WorkoutJson.parse(json)
        val second = WorkoutJson.parse(json)

        assertNotNull(first)
        assertNotNull(second)
        assertEquals(uid, first!!.uid)
        assertEquals(first.uid, second!!.uid)
    }

    @Test
    fun serializedWorkoutKeepsSameUidAfterParsing() {
        val original = Workout(title = "Тренировка", type = WorkoutType.CARDIO)
        val restored = WorkoutJson.parse(original.json)

        assertNotNull(restored)
        assertEquals(original.uid, restored!!.uid)
        assertEquals(original.title, restored.title)
    }
}
