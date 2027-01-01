# Senda Launcher

Launcher de lista para Android, minimalista y de código abierto (GPL-3.0). Kotlin y Jetpack Compose, desde Android 8 (minSdk 26). Habla con el dueño del proyecto en español, de tú, claro y sin relleno.

## Reglas que no cambian

- **Sin permiso de internet, sin telemetría, sin anuncios.** No agregues funciones que lo necesiten, como el clima, salvo que el dueño lo pida.
- No agregues permisos nuevos sin preguntar.
- Código, textos e imágenes propios. Está inspirada en los launchers de lista, pero no usa nombre, iconos ni recursos de Niagara.
- El repositorio es público. No subas claves, datos personales ni capturas reales de un teléfono. Las imágenes de la página, del README y de fastlane son capturas del emulador con apps de ejemplo (parte `pagina` de las pruebas).
- Todo texto visible va en español (`values-es`) y en inglés (`values`).

## Publicar una versión

**No publiques sin que el dueño diga que sí.** Primero dile qué encontraste y qué cambiaría. Ritmo acordado: una por semana mientras haya mejoras de verdad, y después cada 15 días o una al mes. Solo se adelanta por un error serio.

Un push a `main` publica si no existe un release `v<versionName>`. Con la misma versión solo compila.

1. Sube `versionCode` y `versionName` en `app/build.gradle.kts` (1.0.27 es 1000027).
2. Escribe `fastlane/metadata/android/{es-ES,en-US}/changelogs/<versionCode>.txt`, de menos de 500 caracteres. Es el texto del release.
3. Pon al día README.md y README.en.md, incluido «Lo que viene».
4. Prueba en emuladores (abajo) y haz push a `main`.
5. Espera a que «Build APK» y «Compare with a clean build» terminen bien.
6. Con el release ya publicado, cambia en `docs/index.html` y `docs/en/index.html` el enlace de respaldo del botón de descarga (dos por página).

Todos los APK se firman con la misma clave, guardada en los secretos `KEYSTORE*` de Actions. No la cambies ni la regeneres: las actualizaciones dejarían de instalarse.

## Contador del README

`contador.yml` dibuja las descargas y la versión cada 6 horas y tras cada compilación de `main`, y las guarda en la rama `contador`. No borres esa rama ni la fusiones. El dueño borró los releases 1.0.2 a 1.0.15 el 28-12-2026 (sus etiquetas siguen); sus 32 descargas están en `BORRADOS`, dentro de `contador.py`. Si se borra otro release, agrégalo ahí antes. Bajar el APK de un release suma en el contador: en las pruebas usa el artefacto de Actions (`gh run download`), nunca `gh release download`. El 1-1-2027 las pruebas sumaron 91 por error y se restan en `PRUEBAS`.

## Commits

- En español, a nombre de `geraldvaguilar-art` con su correo `noreply` de GitHub, nunca con uno personal.
- Directo a `main`, sin pull request, salvo que lo pidan.
- No fusionar un pull request sin revisar antes que el commit no quede con un correo personal.
- `[skip ci]` sirve para cambios que no tocan la app ni `docs/`. Con `docs/` no lo uses, porque puede frenar la página.

## Probar

El APK se compila en GitHub Actions. Las pruebas en emulador están en la rama `prueba`: `prueba.py` y `.github/workflows/prueba.yml`. Para usarlas, pon esos dos archivos sobre tus cambios y súbelos a `prueba`, nunca a `main`. Partes: `uso`, `copia`, `nuevo`, `senda`, `actualiza` (desde la versión anterior), `propios`, `tres` y `pagina`, en Android 11 (API 30) y 15 (API 35). El resultado sale en el registro como `CHECK BIEN` o `CHECK MAL`, y las capturas en líneas `IMG` en base64.

- En API 30 el selector de archivos del emulador ignora los toques, así que ahí falla restaurar una copia.
- La app de cámara del emulador se cierra sola. No es un fallo de Senda.

## Dónde está cada cosa

En `app/src/main/java/app/senda/launcher/`:

- `ui/LauncherScreen.kt`, `ui/HomeContent.kt`: inicio y navegación. `ui/Customize.kt`, `ui/Themes.kt`, `ui/ClockFaces.kt`: personalizar, temas y relojes.
- `ui/SimpleHome.kt`, `ui/SimpleModeScreen.kt`, `data/SimpleStore.kt`: modo sencillo, para personas mayores o con problemas de visión. Va aparte y no debe tocar los ajustes del inicio normal.
- `data/IconRenderer.kt`, `data/LineIconMap.kt`: estilos de icono y qué dibujo le toca a cada app.
- `data/SendaGlyphs.kt`: los dibujos del estilo «Senda». Las apps que no tienen uno usan el de su propio icono (`sendaOwn`), y la inicial queda solo para los que no dan un dibujo claro.
- `ui/SendaClock.kt`, `ui/Wallpapers.kt`: el reloj «Senda» y la imagen de fondo. Se pone con la pantalla del sistema, sin permisos, y nunca sin que la persona lo confirme.
- `data/FavoritesStore.kt`: el tema «Senda» y las favoritas iniciales van solo en instalaciones nuevas (`isNewInstall`). No cambies los valores por defecto de `Settings()`: a quien nunca tocó los ajustes no se le ha guardado nada, y le cambiaría el inicio al actualizar.
- `data/Backup.kt`: copia de seguridad. Las copias viejas tienen que seguir funcionando.
- `notifications/`: notificaciones y música.

`docs/` es la página (GitHub Pages). Colores de la marca: verde #0F3833, crema #F5EFE2 y naranja #F59C62; en claro, el acento es #B4541A. No quites la etiqueta `google-site-verification` ni cambies la dirección.

## Cuando digan «revisa Senda»

Revisa versiones y fallos de seguridad de las dependencias, cambios de Android, issues, que la página y el botón de descarga funcionen, y las descargas por versión. En ese número cuentan una de la comprobación de Actions por versión y las actualizaciones del dueño. Responde qué es urgente, qué puede esperar y qué no hace falta tocar.

## Pendiente

De la 1.0.26 (no se publicó sola; va dentro de la 1.0.27): herramientas y dependencias al día. AGP 9.5.3, Gradle 9.9.4, Kotlin 2.4.21, Compose BOM 2026.12.00, `compileSdk` 37.1 y las acciones de GitHub. Además: la tarjeta de música abre la app que suena (en Android 14 o más nuevo el sistema ignoraba el toque), el modo sencillo trae dibujos a color (quien ya lo usaba conserva sus iconos) y dos temas nuevos, «Senda nocturna» y «Senda costera», con su fondo y el color de los iconos Senda (`SendaTint`). Kotlin 2.5 va con AGP 9.6, cuando sea estable.

En el emulador de Android 8, si se borran los datos de Senda (`pm clear`) y luego se actualiza, arranca como recién instalada. Ya pasaba con la 1.0.25 y sin ese borrado no ocurre: en esa prueba, desinstala en vez de borrar datos.

La 1.0.27 (publicada el 1 de enero de 2027): tema «Senda al atardecer», accesos directos en el menú de cada app (`AppRepository.shortcuts`, solo si Senda es el inicio predeterminado) y «Claro de día y oscuro de noche» (`autoTheme`). El automático dibuja su propia imagen (`AutoBackground`), porque la letra oscura de Senda clara no se lee sobre un fondo oscuro, y al apagarlo vuelve el aspecto anterior (`rememberLook`, `restoreLook`). Probada en emuladores con Android 8, 11, 13, 15 y 16 (en el 8, solo el tema automático) y en el teléfono del dueño. La 1.0.26 no se publicó sola: va dentro de esta.

El tema automático va por la hora (claro de 6 a 18) o por el modo oscuro del teléfono, a elección (`AutoBy`); por defecto, la hora, porque hay quien tiene el teléfono siempre en oscuro.

Android 16 cerraba Senda al volver atrás con el gesto y un menú abierto («This input is not added to any dispatcher», de Compose 1.13.1). Por eso el manifiesto lleva `enableOnBackInvokedCallback="false"`: no quitarlo sin probar el gesto en Android 16, y revisarlo al subir Compose o targetSdk. La 1.0.25, con Compose anterior, pasó la misma prueba sin cerrarse.

Acordado con el dueño para la próxima versión:

- Contador: restar en `PRUEBAS` las descargas de pruebas que falten (el 1-1-2027 la 1.0.25 subió 3 más, casi seguro de las pruebas: 79 en total, de las que 12 eran anteriores a ese día). «Compare with a clean build» ya corre solo al publicar una versión nueva (en los demás push sale `skipped`): suma una descarga por versión, no por push.
- Página: fusionar la rama `pagina-relojes` (fe8c298). Al traducir `/en/` con el navegador los relojes parpadeaban y se encimaban; ahora solo se reescriben al cambiar el minuto y llevan `translate="no"`, igual que los nombres. Probado en Chromium sin traductor: falta verlo traducido en el teléfono del dueño.

Propuesto, falta que el dueño diga que sí:

- Firma: si faltara el secreto `KEYSTORE`, `build.yml` crearía otra clave y publicaría un APK que no se instala encima del anterior. Hoy no pasa (el secreto está puesto y se usa). Quitar la clave de reserva y la caché, y que falle si falta el secreto o si el certificado del APK no es el de siempre (2ae1d93c…).

Sin hacer:

- Antes de usar `targetSdk` 37: límite de memoria de los widgets, sin bloqueo de giro en tablets y revisar `MODE_BACKGROUND_ACTIVITY_START_ALLOWED`.

Para el dueño (fuera del código):

- Verificación de desarrolladores de Android: desde 2027 los teléfonos certificados de todo el mundo la exigirán, también para APK de GitHub (ya rige en Brasil, Indonesia, Singapur y Tailandia). https://developer.android.com/developer-verification

Por comprobar en un teléfono:

- Que Firefox en pausa ya no salga como notificación (1.0.24).
- Modo sencillo con TalkBack.
- Que los iconos con rayitas en el borde salgan limpios y centrados en los estilos temáticos.

Ideas sin fecha: más dibujos para iconos, portugués, botón de donaciones. Quita de esta lista lo que ya esté hecho.
