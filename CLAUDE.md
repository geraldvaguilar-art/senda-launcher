# Senda Launcher

Launcher de lista para Android, minimalista y de código abierto (GPL-3.0). Kotlin y Jetpack Compose, desde Android 8 (minSdk 26). Habla con el dueño del proyecto en español, de tú, claro y sin relleno.

## Reglas que no cambian

- **Sin permiso de internet, sin telemetría, sin anuncios.** No agregues funciones que lo necesiten, como el clima, salvo que el dueño lo pida.
- No agregues permisos nuevos sin preguntar.
- Código, textos e imágenes propios. Está inspirada en los launchers de lista, pero no usa nombre, iconos ni recursos de Niagara.
- El repositorio es público. No subas claves, datos personales ni capturas reales de un teléfono. Las imágenes de la página y del README son recreaciones con apps de ejemplo.
- Todo texto visible va en español (`values-es`) y en inglés (`values`).

## Publicar una versión

**No publiques sin que el dueño diga que sí.** Primero dile qué encontraste y qué cambiaría. Ritmo acordado: una por semana mientras haya mejoras de verdad, y después cada 15 días o una al mes. Solo se adelanta por un error serio.

Un push a `main` publica si no existe un release `v<versionName>`. Con la misma versión solo compila.

1. Sube `versionCode` y `versionName` en `app/build.gradle.kts` (1.0.23 es 1000023).
2. Escribe `fastlane/metadata/android/{es-ES,en-US}/changelogs/<versionCode>.txt`, de menos de 500 caracteres. Es el texto del release.
3. Pon al día README.md y README.en.md, incluido «Lo que viene».
4. Prueba en emuladores (abajo) y haz push a `main`.
5. Espera a que «Build APK» y «Compare with a clean build» terminen bien.
6. Con el release ya publicado, cambia en `docs/index.html` y `docs/en/index.html` el enlace de respaldo del botón de descarga (dos por página).

Todos los APK se firman con la misma clave, guardada en los secretos `KEYSTORE*` de Actions. No la cambies ni la regeneres: las actualizaciones dejarían de instalarse.

## Contador del README

`contador.yml` dibuja las descargas y la versión cada 6 horas y tras cada compilación de `main`, y las guarda en la rama `contador`. No borres esa rama ni la fusiones. El dueño va a borrar a mano los releases 1.0.2 a 1.0.15, dejando sus etiquetas; sus 32 descargas ya están en `BORRADOS`, dentro de `contador.py`. Si se borra otro release, agrégalo ahí antes.

## Commits

- En español, a nombre de `geraldvaguilar-art` con su correo `noreply` de GitHub, nunca con uno personal.
- Directo a `main`, sin pull request, salvo que lo pidan.
- No fusionar un pull request sin revisar antes que el commit no quede con un correo personal.
- `[skip ci]` sirve para cambios que no tocan la app ni `docs/`. Con `docs/` no lo uses, porque puede frenar la página.

## Probar

El APK se compila en GitHub Actions. Las pruebas en emulador están en la rama `prueba`: `prueba.py` y `.github/workflows/prueba.yml`. Para usarlas, pon esos dos archivos sobre tus cambios y súbelos a `prueba`, nunca a `main`. Partes: `uso`, `copia` y `nuevo`, en Android 11 (API 30) y 15 (API 35). El resultado sale en el registro como `CHECK BIEN` o `CHECK MAL`, y las capturas en líneas `IMG` en base64.

- En API 30 el selector de archivos del emulador ignora los toques, así que ahí falla restaurar una copia.
- La app de cámara del emulador se cierra sola. No es un fallo de Senda.

## Dónde está cada cosa

En `app/src/main/java/app/senda/launcher/`:

- `ui/LauncherScreen.kt`, `ui/HomeContent.kt`: inicio y navegación. `ui/Customize.kt`, `ui/Themes.kt`, `ui/ClockFaces.kt`: personalizar, temas y relojes.
- `ui/SimpleHome.kt`, `ui/SimpleModeScreen.kt`, `data/SimpleStore.kt`: modo sencillo, para personas mayores o con problemas de visión. Va aparte y no debe tocar los ajustes del inicio normal.
- `data/IconRenderer.kt`, `data/LineIconMap.kt`: estilos de icono y qué dibujo le toca a cada app.
- `data/Backup.kt`: copia de seguridad. Las copias viejas tienen que seguir funcionando.
- `notifications/`: notificaciones y música.

`docs/` es la página (GitHub Pages). No quites la etiqueta `google-site-verification` ni cambies la dirección.

## Cuando digan «revisa Senda»

Revisa versiones y fallos de seguridad de las dependencias, cambios de Android, issues, que la página y el botón de descarga funcionen, y las descargas por versión. En ese número cuentan una de la comprobación de Actions por versión y las actualizaciones del dueño. Responde qué es urgente, qué puede esperar y qué no hace falta tocar.

## Pendiente

Para la 1.0.24 (en pausa: no empezar ni publicar hasta que el dueño avise):

- Van los tres primeros de la revisión (abajo), el arreglo del video en pausa y el icono nuevo.
- Icono: ya está hecho en la rama `icono` (un solo commit, 7652e02). Traerlo con cherry-pick, sin rediseñarlo, junto con el cambio de versión; reemplaza al 6ad5abd, que tenía otro color. Ver en el emulador cómo queda, también con los iconos temáticos de Android, añadirlo a las novedades y, cuando esté en `main`, borrar la rama `icono`.
- En la rama `prueba` hay un adelanto de los cambios y sus pruebas, sin probar.
- Ya en `main`, sin publicar: los reproductores en pausa ya no salen como notificación. Falta confirmarlo con Firefox en un teléfono.

Para la 1.0.25 (solo anotado, sin empezar). Lista cerrada por el dueño el 28-12-2026: son estos nueve puntos, y las ideas nuevas van a la 1.0.26. El modelo son las imágenes de `diseno/tema-senda/`, en la rama `tema-senda`:

1. Iconos «Senda»: como en la muestra. Borde crema muy fino sobre fondo oscuro, e inicial con punto naranja en las apps sin dibujo propio. Es una opción más, y no va por defecto en el modo sencillo.
2. Tema «Senda» nuevo, en oscuro y claro: iconos Senda y el reloj «Senda» (punto 7). Oscuro: texto #F5EFE2 y acento #F59C62. Claro: texto #0F3833 y acento #B4541A. El tema que hoy se llama «Senda» pasa a llamarse «Original», sin más cambios.
3. En Temas, sección «Imagen de fondo» para cualquier tema: «Dejar la que tengo» (marcada por defecto), «La del tema» (solo si trae una) y «Elegir otra imagen». Nunca cambiar el fondo sin que la persona lo confirme.
4. Sin permisos nuevos: usar `WallpaperManager.getCropAndSetWallpaperIntent` y, si el teléfono no lo admite, el selector de fondos que ya existe.
5. Los fondos van dentro de la app, comprimidos para que pesen poco.
6. Al publicarla, actualizar la página (es/en), los README (es/en), la portada para compartir y las capturas de fastlane con el tema «Senda». Capturas reales del emulador, con apps de ejemplo y sin datos personales, nunca la maqueta. Los dos fondos ya están para descargar en la página (sección `#fondos`). No quitar la etiqueta `google-site-verification` ni cambiar la dirección. El dueño quiere hacer este punto desde su chat de consultas: preguntarle antes de empezarlo. En la página, además: cambiar los azules por verde, crema y naranja, subir el reloj en la imagen de la portada y sumar los nuevos a «36 relojes» y «21 temas» (también en README y fastlane). La lista de apps ya se cambió por una de ejemplo.
7. Reloj «Senda», el camino del día (`muestra-reloj.png`): cifras propias de una sola línea redondeada, la hora en el color del texto y los minutos en el de acento. Debajo, un sendero con un punto de acento que avanza de medianoche a medianoche; lo ya recorrido va lleno y el resto, tenue. Es un reloj más, que se puede usar con cualquier tema, y respeta 12 o 24 h y el tamaño elegido.
8. El tema «Senda» (oscuro) viene por defecto en las instalaciones nuevas, con sus iconos y su reloj. El modo sencillo no cambia. Al abrir Senda por primera vez se pregunta qué fondo usar, con una vista previa de cada uno: «Mi imagen actual» o «La de Senda». Sin marcar ninguna de antemano; si la persona no contesta, se queda la suya. Se puede cambiar después en Temas.
   - Quien ya usa Senda no debe notar ningún cambio al actualizar. Ojo: a quien nunca tocó los ajustes no se le ha guardado nada en `senda_settings`, así que cambiar los valores de `Settings()` le cambiaría el inicio. Dejar esos valores como están y aplicar el tema solo si `FavoritesStore.isNewInstall` es verdadero, antes de guardar las primeras favoritas.
   - Probar en el emulador: instalación nueva; actualización desde la 1.0.23 sin haber tocado nada; actualización con ajustes propios; y restaurar una copia vieja.
9. Favoritas iniciales, solo en instalaciones nuevas: Teléfono, WhatsApp, Cámara, Galería, navegador y Ajustes del sistema, en ese orden. Hoy `FavoritesStore.seedIfNeeded` pone teléfono, mensajes, cámara y navegador.
   - Buscar cada una por su función, no por marca, y usar el nombre que le da el teléfono (Ajustes o Configuración). WhatsApp solo si está instalada (`com.whatsapp` o `com.whatsapp.w4b`); si no está, Mensajes en su lugar. Si falta alguna, se salta sin dejar hueco. Sin repetidas ni permisos nuevos.
   - Debajo de la última favorita, una fila «Agregar apps» con un «+» que abre el editor de apps de inicio que ya existe. Solo en instalaciones nuevas; desaparece al editar las favoritas o al cerrarla con la «×». El lápiz se queda. Que se vea entera en pantallas pequeñas.
   - No tocar las favoritas de quien ya usa Senda, ni las del modo sencillo.

Para la 1.0.26: nada todavía.

Encontrado en la revisión del 27-12-2026, sin hacer. Los tres primeros van en la 1.0.24:

- La hora del próximo evento sale en 24 h aunque el teléfono use 12 h (`ui/HomeHeader.kt`).
- En inglés, la fuente del sistema se llama «Sistema» (`data/Settings.kt`).
- Al cambiar el idioma del teléfono, los nombres de las apps seguirían en el anterior hasta que Senda se reinicie. Visto en el código (`data/AppRepository.kt`), sin probar.
- Kotlin 2.3.21 tiene un fallo grave al compilar, CVE-2026-53914 (caché de compilación manipulada). Riesgo bajo aquí; subir a 2.4.20 o más.
- Dependencias atrasadas: AGP 8.13.2 (hay 9.5), Gradle 9.4.0 (9.9.4), Compose BOM 2026.02.01 (2026.12.00), core 1.18.0 (1.20.0), activity 1.12.4 (1.13.1), lifecycle 2.10.0 (2.11.1). Subir con pruebas, no justo antes de publicar.
- Actions avisa que `checkout`, `setup-java`, `upload-artifact` y `setup-gradle` v4 usan Node 20, ya retirado; `setup-java` v4 ya no recibe cambios.
- Antes de usar `targetSdk` 37: límite de memoria de los widgets, sin bloqueo de giro en tablets y revisar `MODE_BACKGROUND_ACTIVITY_START_ALLOWED`.

Para el dueño (fuera del código):

- Verificación de desarrolladores de Android: desde 2027 los teléfonos certificados de todo el mundo la exigirán, también para APK de GitHub (ya rige en Brasil, Indonesia, Singapur y Tailandia). https://developer.android.com/developer-verification

Por comprobar en un teléfono:

- Modo sencillo con TalkBack.
- Que los iconos con rayitas en el borde salgan limpios y centrados en los estilos temáticos.

Ideas sin fecha: más dibujos para iconos, portugués, botón de donaciones. Quita de esta lista lo que ya esté hecho.
