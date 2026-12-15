package ru.fittrack.app.data

import org.json.JSONArray
import org.json.JSONObject
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutJson
import ru.fittrack.app.model.json
import timber.log.Timber
import java.io.File

/** Загрузка и сохранение выполняются вызывающей стороной не на главном потоке. */
class FileStorage(private val file: File) {
    private val mutableItems = mutableListOf<Workout>()
    val items: List<Workout> get() = mutableItems.toList()

    fun add(item: Workout) {
        mutableItems.removeAll { it.uid == item.uid }
        mutableItems.add(item)
        Timber.d("FileStorage.add: %s", item.uid)
    }

    fun delete(uid: String) {
        mutableItems.removeAll { it.uid == uid }
        Timber.d("FileStorage.delete: %s", uid)
    }

    fun save() {
        val array = JSONArray().apply { mutableItems.forEach { put(it.json) } }
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(array.toString(), Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            temp.copyTo(file, overwrite = true)
            temp.delete()
        }
        Timber.i("FileStorage.save: %s workouts", mutableItems.size)
    }

    fun load() {
        if (!file.exists()) {
            Timber.i("FileStorage.load: first start")
            mutableItems.clear()
            return
        }
        val content = file.readText(Charsets.UTF_8)
        val array = runCatching { JSONArray(content) }.getOrElse {
            Timber.e(it, "FileStorage.load: invalid file")
            return // На повреждённом файле старые данные в памяти не затираются.
        }
        val restored = mutableListOf<Workout>()
        for (index in 0 until array.length()) {
            val entry: JSONObject = array.optJSONObject(index) ?: continue
            val item = WorkoutJson.parse(entry)
            if (item == null) Timber.w("Skipping invalid workout JSON at position %s", index)
            else restored.add(item)
        }
        mutableItems.clear()
        mutableItems.addAll(restored.distinctBy { it.uid })
        Timber.i("FileStorage.load: %s workouts", mutableItems.size)
    }
}
