package app.senda.launcher.data

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class IconPackInfo(val packageName: String, val label: String)

/**
 * Icon packs made for other launchers (the common ADW / Nova format): an `appfilter.xml` that maps
 * each app component to a drawable inside the pack.
 */
class IconPack(private val context: Context, val packageName: String) {
    private val resources: Resources? = runCatching {
        context.packageManager.getResourcesForApplication(packageName)
    }.getOrNull()

    private val map: Map<String, String> by lazy { parseAppFilter() }

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilter(): Map<String, String> {
        val res = resources ?: return emptyMap()
        val result = HashMap<String, String>()
        val parser: XmlPullParser = runCatching {
            val id = res.getIdentifier("appfilter", "xml", packageName)
            if (id != 0) res.getXml(id) else XmlPullParserFactory.newInstance().newPullParser().apply {
                setInput(res.assets.open("appfilter.xml"), "UTF-8")
            }
        }.getOrNull() ?: return emptyMap()
        runCatching {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (component != null && drawable != null) {
                        val key = component.removePrefix("ComponentInfo{").removeSuffix("}")
                        result.putIfAbsent(key, drawable)
                    }
                }
                event = parser.next()
            }
        }
        return result
    }

    @SuppressLint("DiscouragedApi")
    fun iconFor(component: ComponentName, densityDpi: Int): Drawable? {
        val res = resources ?: return null
        val name = map[component.flattenToString()]
            ?: map[component.packageName + "/" + component.className]
            ?: return null
        val id = res.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        return runCatching { res.getDrawableForDensity(id, densityDpi, null) }.getOrNull()
    }

    companion object {
        private val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
        )

        fun installed(context: Context): List<IconPackInfo> {
            val pm = context.packageManager
            return actions.flatMap { action ->
                runCatching { pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA) }
                    .getOrDefault(emptyList())
            }
                .map { it.activityInfo.packageName }
                .distinct()
                .map { pkg ->
                    val label = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(pkg)
                    IconPackInfo(pkg, label)
                }
                .sortedBy { it.label.lowercase() }
        }
    }
}
