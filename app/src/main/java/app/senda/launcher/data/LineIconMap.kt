package app.senda.launcher.data

import android.content.pm.ApplicationInfo
import java.text.Normalizer

/** Chooses the line drawing that best describes an app: by package, then by name, then by category. */
internal object LineIconMap {

    /** Parts of package names. The first match wins, so specific entries go first. */
    private val packages = listOf(
        "whatsapp" to "chat-phone",
        "com.openai" to "sparkles", "google.android.apps.bard" to "sparkles", "com.anthropic" to "asterisk",
        "telegram" to "send", "facebook.orca" to "message-circle", "com.discord" to "gamepad-2",
        "com.instagram" to "instagram", "com.facebook" to "facebook", "com.twitter" to "twitter",
        "com.linkedin" to "linkedin", "com.snapchat" to "ghost", "com.pinterest" to "pin", "threads" to "at-sign",
        "com.zhiliaoapp" to "music", "com.ss.android.ugc" to "music", "tv.twitch" to "twitch", "com.github.android" to "github",
        "apps.youtube.music" to "disc-3", "youtube" to "youtube", "com.netflix" to "film", "disney" to "film",
        "primevideo" to "film", "com.spotify" to "headphones", "com.soundcloud" to "cloud",
        "org.mozilla" to "flame", "com.android.chrome" to "globe", "com.brave" to "shield", "com.opera" to "globe",
        "com.microsoft.emmx" to "compass", "com.google.android.gm" to "mail", "outlook" to "mail",
        "com.android.vending" to "play", "fdroid" to "store", "aurora.store" to "store",
        "com.google.android.googlequicksearchbox" to "search", "apps.maps" to "map-pin", "com.waze" to "car",
        "com.ubercab.eats" to "utensils", "com.ubercab" to "car", "apps.docs.editors.sheets" to "table",
        "apps.docs.editors.slides" to "presentation", "apps.docs.editors" to "file-text", "apps.docs" to "cloud",
        "apps.photos" to "image", "apps.translate" to "languages", "apps.meetings" to "video", "us.zoom" to "video",
        "apps.nbu.files" to "folder", "apps.classroom" to "graduation-cap", "apps.fitness" to "activity",
        "com.duolingo" to "languages", "com.shazam" to "music", "com.paypal" to "wallet", "walletnfcrel" to "wallet",
        "microsoft.office.word" to "file-text", "microsoft.office.excel" to "table", "microsoft.office.powerpoint" to "presentation",
        "microsoft.teams" to "users", "cn.wps" to "file-text", "touchtype.swiftkey" to "keyboard", "inputmethod" to "keyboard",
        "org.readera" to "book-open", "com.epson" to "printer", "bitfire.davdroid" to "refresh-cw", "com.dreamgames" to "crown",
        "com.termux" to "terminal", "com.canva" to "palette", "com.ebay" to "shopping-cart", "revanced" to "wrench", "repatch" to "wrench",
    )

    /** Words in the visible name, without accents, in Spanish and English. */
    private val words = listOf(
        "banca|banco|bank|banking|cooperativa|coopealianza|coopenae|coopeande|bac|bcr|bncr|sinpe|finanzas|finance|dinero|money|pagos" to "circle-dollar-sign",
        "camara|camera" to "camera",
        "calendario|calendar|agenda" to "calendar",
        "configuracion|ajustes|settings|preferencias" to "settings",
        "galeria|gallery|fotos|photos|album" to "image",
        "telefono|phone|llamadas|dialer|marcador" to "phone",
        "mensajes|messages|messaging|sms|mensajeria" to "message-square",
        "chat|messenger" to "message-circle",
        "contactos|contacts|personas" to "contact",
        "calculadora|calculator|calces" to "calculator",
        "reloj|clock|alarma|alarm|cronometro|timer" to "clock",
        "archivos|files|file|gestor|explorador|documentos" to "folder",
        "notas|notes|note|keep|notion|block" to "notebook-pen",
        "clima|weather|tiempo" to "cloud-sun",
        "correo|mail|email|gmail" to "mail",
        "musica|music|reproductor|beatstar" to "music",
        "podcast|podcasts|audiolibros|soundcore|anker|auriculares|earbuds|buds" to "headphones",
        "radio" to "radio",
        "grabadora|recorder|voz|voice" to "mic",
        "tdmax|tubi|peliculas|movies|cine|cinema|series|hbo|max|vix" to "film",
        "tv|television|cable|stream" to "tv",
        "video|videos|vlc" to "square-play",
        "navegador|browser|internet|web" to "globe",
        "mapas|maps|gps|navegacion" to "map-pin",
        "brujula|compass" to "compass",
        "tienda|store|market|shop" to "store",
        "compras|shopping|amazon|temu|shein|aliexpress|supermercado|walmart" to "shopping-cart",
        "comida|food|restaurante|pedidos|recetas" to "utensils",
        "taxi|didi|uber|auto|car" to "car",
        "vuelos|flights|viajes|travel|booking|airbnb" to "plane",
        "salud|health|ccss|edus" to "heart-pulse",
        "medico|doctor|clinica|hospital|farmacia" to "stethoscope",
        "gym|gimnasio|fitness|ejercicio|workout" to "dumbbell",
        "libros|books|kindle|lector|reader|biblia|bible|biblioteca" to "book-open",
        "noticias|news|periodico|diario" to "newspaper",
        "escuela|universidad|aula|campus|moodle|classroom|ucr|uned" to "graduation-cap",
        "traductor|translate|translator|idiomas" to "languages",
        "juegos|juego|games|game" to "gamepad-2",
        "linterna|flashlight" to "flashlight",
        "qr|escaner|scanner|scan" to "qr-code",
        "seguridad|security|antivirus|vpn|proteccion" to "shield",
        "authenticator|autenticador|contrasenas|password|passwords|bitwarden|bloqueo" to "lock",
        "billetera|wallet|cartera" to "wallet",
        "descargas|downloads|download|downloader|torrent|adm|idm" to "download",
        "nube|cloud|drive|dropbox|onedrive" to "cloud",
        "wifi|red|router|speedtest" to "wifi",
        "casa|home|hogar" to "house",
        "paquetes|envios|correos|delivery" to "package",
        "temas|themes|fondos|wallpaper|wallpapers" to "palette",
        "dibujo|draw|sketch|paint|editor|design" to "pen-tool",
        "teclado|keyboard" to "keyboard",
        "impresora|printer|print|imprimir" to "printer",
        "parqueo|parking|estacionamiento|epark" to "square-parking",
        "transcribir|transcripcion|transkriptor|transcribe|transcriber" to "audio-lines",
        "readera" to "book-open",
        "trabajo|work|office|empleo|teams" to "briefcase",
        "herramientas|tools|utilidades|manager|optimizador" to "wrench",
        "ia|ai|copilot|gemini|gpt|asistente|assistant" to "sparkles",
        "bot|robot" to "bot",
        "regalos|gift|recompensas|rewards" to "gift",
        "marcadores|bookmarks|pocket" to "bookmark",
        "comunidad|community|grupos|social" to "users",
        "dispositivo|device|sim" to "smartphone",
    ).flatMap { (keys, glyph) -> keys.split('|').map { it to glyph } }.toMap()

    private val marks = Regex("\\p{Mn}+")
    private val separators = Regex("[^a-z0-9]+")

    /** A drawing chosen because the app is known or its name says what it is, or null. */
    fun known(packageName: String, label: String): String? {
        packages.firstOrNull { (part, _) -> packageName.contains(part, ignoreCase = true) }?.let { return it.second }
        val plain = Normalizer.normalize(label, Normalizer.Form.NFD).replace(marks, "").lowercase()
        return plain.split(separators).firstNotNullOfOrNull { words[it] }
    }

    /** A generic drawing for apps whose own icon cannot be turned into a glyph, or null. */
    fun generic(category: Int): String? = when (category) {
        ApplicationInfo.CATEGORY_GAME -> "gamepad-2"
        ApplicationInfo.CATEGORY_AUDIO -> "music"
        ApplicationInfo.CATEGORY_VIDEO -> "film"
        ApplicationInfo.CATEGORY_IMAGE -> "image"
        ApplicationInfo.CATEGORY_SOCIAL -> "users"
        ApplicationInfo.CATEGORY_NEWS -> "newspaper"
        ApplicationInfo.CATEGORY_MAPS -> "map-pin"
        else -> null
    }
}
