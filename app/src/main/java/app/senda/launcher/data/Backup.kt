package app.senda.launcher.data

import android.content.Context
import android.graphics.Typeface
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64

/**
 * Turns the home screen into one text file and back: settings, favorites, changes made to the apps
 * and the pictures and font they need. How often each app is opened is left out on purpose.
 */
class Backup(
    private val context: Context,
    private val settings: SettingsStore,
    private val favorites: FavoritesStore,
    private val edits: AppEditsStore,
    private val simple: SimpleStore,
) {
    fun create(): String {
        val images = JSONObject()
        edits.edits.value.values.mapNotNull { AppIcons.imageOf(it.icon) }.distinct().forEach { name ->
            val file = edits.imageFile(name)
            if (file.exists()) images.put(name, encode(file))
        }
        val font = settings.settings.value.customFontPath?.let(::File)?.takeIf { it.exists() }
        return JSONObject()
            .put("app", APP)
            .put("version", 1)
            .put("settings", settings.export())
            .put("favorites", JSONArray(favorites.keys.value))
            .put("apps", AppEditsStore.toJson(edits.edits.value))
            .put("images", images)
            .put("simple", simple.mode.value.toJson())
            .apply { if (font != null) put("font", encode(font)) }
            .toString(1)
    }

    /** Replaces everything with what the file says. Returns false, changing nothing, if it is not a Senda backup. */
    fun restore(text: String): Boolean {
        val json = runCatching { JSONObject(text) }.getOrNull() ?: return false
        val newSettings = json.optJSONObject("settings")
        val newFavorites = json.optJSONArray("favorites")
        val newApps = json.optJSONObject("apps")
        if (json.opt("app") != APP || newSettings == null || newFavorites == null || newApps == null) return false

        // The pictures get new files, so a wrong name in the backup cannot touch any other file.
        val images = json.optJSONObject("images") ?: JSONObject()
        val renamed = mutableMapOf<String, String?>()
        val apps = AppEditsStore.fromJson(newApps).mapValues { (_, edit) ->
            val name = AppIcons.imageOf(edit.icon) ?: return@mapValues edit
            val icon = renamed.getOrPut(name) {
                decode(images.opt(name))?.let { bytes ->
                    edits.newImageFile().also { it.writeBytes(bytes) }.name.let(AppIcons::image)
                }
            }
            edit.copy(icon = icon)
        }
        settings.import(newSettings, decode(json.opt("font"))?.let(::saveFont))
        favorites.replaceAll((0 until newFavorites.length()).mapNotNull { newFavorites.opt(it) as? String })
        edits.replaceAll(apps)
        // Copies made before the simple mode existed leave it as it is.
        json.optJSONObject("simple")?.let { saved -> simple.update { SimpleMode.fromJson(saved) } }
        return true
    }

    private fun saveFont(bytes: ByteArray): String? {
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val file = File(dir, "custom_${System.currentTimeMillis()}.ttf")
        file.writeBytes(bytes)
        val valid = runCatching { Typeface.Builder(file).build() != null }.getOrDefault(false)
        if (!valid) {
            file.delete()
            return null
        }
        dir.listFiles()?.filter { it != file }?.forEach { it.delete() }
        return file.absolutePath
    }

    private fun encode(file: File): String = Base64.getEncoder().encodeToString(file.readBytes())

    private fun decode(value: Any?): ByteArray? =
        (value as? String)?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }

    companion object {
        private const val APP = "senda"
        const val MAX_BYTES = 30 * 1024 * 1024
    }
}
