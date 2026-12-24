package app.senda.launcher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.io.File

/** What the user changed in one app: its name, its icon (see [AppIcons]) and whether it is hidden. */
data class AppEdit(val name: String? = null, val icon: String? = null, val hidden: Boolean = false)

/** Ids of the icons that can be picked for an app. No id means the icon of the current style. */
object AppIcons {
    const val ORIGINAL = "original"
    private const val DRAWING = "drawing:"
    private const val IMAGE = "image:"
    private val imageName = Regex("[a-z0-9_]{1,64}\\.png")

    val drawings: List<String> = LineGlyphs.paths.keys.map { DRAWING + it }

    fun image(fileName: String) = IMAGE + fileName
    fun drawingOf(id: String?): String? = id?.takeIf { it.startsWith(DRAWING) }?.removePrefix(DRAWING)
    fun imageOf(id: String?): String? = id?.takeIf { it.startsWith(IMAGE) }?.removePrefix(IMAGE)

    fun isValid(id: String): Boolean =
        id == ORIGINAL || drawingOf(id) in LineGlyphs.paths || imageOf(id)?.matches(imageName) == true
}

/** Keeps the changes made to each app, by [AppInfo.key]. */
class AppEditsStore(context: Context) {
    private val prefs = context.getSharedPreferences("senda_apps", Context.MODE_PRIVATE)
    private val imageDir = File(context.filesDir, "icons")

    private val _edits = MutableStateFlow(
        runCatching { fromJson(JSONObject(prefs.getString(EDITS, null) ?: "{}")) }.getOrDefault(emptyMap())
    )
    val edits: StateFlow<Map<String, AppEdit>> = _edits

    fun update(key: String, transform: (AppEdit) -> AppEdit) {
        replaceAll(_edits.value + (key to transform(_edits.value[key] ?: AppEdit())))
    }

    fun replaceAll(edits: Map<String, AppEdit>) {
        val kept = edits.filterValues { it != AppEdit() }
        _edits.value = kept
        prefs.edit().putString(EDITS, toJson(kept).toString()).apply()
        // Pictures that no app uses any more.
        val used = kept.values.mapNotNull { AppIcons.imageOf(it.icon) }.toSet()
        imageDir.listFiles()?.filter { it.name !in used }?.forEach { it.delete() }
    }

    fun imageFile(name: String) = File(imageDir, name)

    /** An unused file for a new picture. */
    fun newImageFile(): File {
        imageDir.mkdirs()
        var id = System.currentTimeMillis()
        while (File(imageDir, "icon_$id.png").exists()) id++
        return File(imageDir, "icon_$id.png")
    }

    companion object {
        private const val EDITS = "edits"
        const val MAX_NAME = 60

        fun toJson(edits: Map<String, AppEdit>) = JSONObject().apply {
            edits.forEach { (key, edit) ->
                put(key, JSONObject().apply {
                    edit.name?.let { put("name", it) }
                    edit.icon?.let { put("icon", it) }
                    if (edit.hidden) put("hidden", true)
                })
            }
        }

        /** Reads the changes and leaves out anything that is not valid. */
        fun fromJson(json: JSONObject): Map<String, AppEdit> = buildMap {
            json.keys().forEach { key ->
                val item = json.optJSONObject(key) ?: return@forEach
                val edit = AppEdit(
                    name = (item.opt("name") as? String)?.trim()?.take(MAX_NAME)?.ifEmpty { null },
                    icon = (item.opt("icon") as? String)?.takeIf(AppIcons::isValid),
                    hidden = item.opt("hidden") == true,
                )
                if (edit != AppEdit()) put(key, edit)
            }
        }
    }
}
