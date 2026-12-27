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

## Commits

- En español, a nombre de `geraldvaguilar-art` con su correo `noreply` de GitHub, nunca con uno personal.
- Directo a `main`, sin pull request, salvo que lo pidan.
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

Para la 1.0.24:

- Ya en `main`, sin publicar: los reproductores en pausa ya no salen como notificación. Falta confirmarlo con Firefox en un teléfono.

Por comprobar en un teléfono:

- Modo sencillo con TalkBack.
- Que los iconos con rayitas en el borde salgan limpios y centrados en los estilos temáticos.

Ideas sin fecha: más dibujos para iconos, portugués, botón de donaciones. Quita de esta lista lo que ya esté hecho.
