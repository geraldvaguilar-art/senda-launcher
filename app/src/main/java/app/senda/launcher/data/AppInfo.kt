package app.senda.launcher.data

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.os.UserHandle
import java.text.Normalizer

/** One launchable activity (an icon in the app list), possibly from a work profile. */
class AppInfo(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val isMainProfile: Boolean,
    internal val activityInfo: LauncherActivityInfo,
) {
    val packageName: String get() = component.packageName

    /** Stable id used for favorites and icon cache. */
    val key: String = component.flattenToShortString() + "#" + user.hashCode()

    /** Id used to match notifications, which are per package and user. */
    val notificationKey: String = notificationKey(component.packageName, user)

    /** Name without accents or capitals, for the search. */
    val searchText: String = plain(label)

    /** Section of the A–Z list: an uppercase letter without accents, or '#'. */
    val letter: Char = sectionLetter(label)

    override fun equals(other: Any?) = other is AppInfo && other.key == key && other.label == label
    override fun hashCode() = key.hashCode()

    companion object {
        fun notificationKey(packageName: String, user: UserHandle) = packageName + "|" + user.hashCode()

        private val marks = Regex("\\p{Mn}+")

        fun plain(text: String): String =
            Normalizer.normalize(text.trim(), Normalizer.Form.NFD).replace(marks, "").lowercase()

        fun sectionLetter(label: String): Char {
            val first = label.trim().firstOrNull() ?: return '#'
            val plain = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
                .replace(marks, "")
                .uppercase()
                .firstOrNull() ?: return '#'
            return if (plain in 'A'..'Z') plain else '#'
        }
    }
}
