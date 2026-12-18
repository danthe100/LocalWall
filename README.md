# LocalWall

**LocalWall** es una aplicación Android local y privada para rotar fondos de pantalla organizados por álbumes. Tus fotos, tus fondos, tú decides: recorta tus fotos al tamaño real de la pantalla, aplica efectos de legibilidad, programa cambios automáticos y controla la rotación desde widgets, atajos directos o el mosaico de ajustes rápidos. Todo funciona sin conexión y tus datos permanecen en tu dispositivo.

- **Paquete:** `app.localwall.hdanlabs.android`
- **Categoría:** Personalización (F-Droid: `Wallpaper`, opcionalmente `Theming`)
- **Eslogan:** «Tus fotos. Tus fondos. Tú decides.»
- **Versión:** 1.1 (versionCode 2)
- **Requisitos:** Android 8.0 o superior (API 26+); compilada con compileSdk/targetSdk 35
- **Apoyar el proyecto:** [Ko-fi](https://ko-fi.com/danthe100)
- **Licencia:** GNU General Public License v3.0 o posterior (ver [LICENSE](LICENSE))

## Capturas

| Inicio | Álbumes | Álbum | Apariencia |
| --- | --- | --- | --- |
| ![Inicio](fastlane/metadata/android/es-ES/images/phoneScreenshots/1.png) | ![Álbumes](fastlane/metadata/android/es-ES/images/phoneScreenshots/2.png) | ![Álbum](fastlane/metadata/android/es-ES/images/phoneScreenshots/3.png) | ![Apariencia](fastlane/metadata/android/es-ES/images/phoneScreenshots/4.png) |

| Efectos | Ajustes de efectos | Copia de seguridad | Widget |
| --- | --- | --- | --- |
| ![Efectos](fastlane/metadata/android/es-ES/images/phoneScreenshots/5.png) | ![Ajustes de efectos](fastlane/metadata/android/es-ES/images/phoneScreenshots/6.png) | ![Copia de seguridad](fastlane/metadata/android/es-ES/images/phoneScreenshots/7.png) | ![Widget](fastlane/metadata/android/es-ES/images/phoneScreenshots/8.png) |

## Funciones

### Álbumes e imágenes

- Crea, renombra y elimina álbumes.
- Importa una o varias fotos a la vez desde el selector del sistema.
- **Recortar a pantalla:** pulsa «Recortar», elige una foto desde la galería del dispositivo y encuadra con arrastre y zoom la sección que quieres destacar. El recorte se guarda como una imagen nueva del álbum con el tamaño exacto de la pantalla (por ejemplo, 750 × 1334 px).
- Los originales se guardan dentro de la app (`files/albums/images/`) y los recortes generados se guardan en `files/albums/cropped/`.
- Elimina fotos individuales con confirmación.
- Selecciona una foto para aplicarla como fondo o pulsa «Aplicar fondo» para la siguiente del álbum activo.

### Fondos ajustados a la pantalla

- El fondo se genera a la resolución real de la pantalla del dispositivo (en Android 11+ se consulta `WindowManager.maximumWindowMetrics`), respetando la orientación EXIF de la foto.
- **Rellenar:** recorta y escala la imagen para cubrir toda la pantalla.
- **Ajustar:** muestra la imagen completa y rellena los bordes con una copia desenfocada.
- **Efectos:** oscurecido, desenfoque y viñeta con vista previa en tiempo real. El botón «Aplicar al fondo actual» regenera el fondo con los efectos elegidos.
- **Pantalla de bloqueo:** opción para aplicar el mismo fondo al escritorio y a la pantalla de bloqueo.

### Rotación automática

- Programación con WorkManager.
- Intervalos de 15 y 30 minutos; 1, 3, 6, 12 y 24 horas.
- Orden secuencial o aleatorio.
- Pausa y reanudación inmediatas desde Inicio o Ajustes.

### Widgets, atajos y mosaico

- **Widget 1x1 «Siguiente fondo»:** aplica el siguiente fondo del álbum activo sin abrir la app.
- **Widget 1x1 «Cambiar álbum»:** abre el selector de álbum para cambiar el álbum activo.
- **Widget combinado 3x1 «Fondo y álbum»:** reúne los dos accesos en un solo widget.
- Los widgets usan **colores dinámicos Material You** en Android 12 o superior (con paleta Material de respaldo en versiones anteriores). Al añadir o reconfigurar cada widget se puede ajustar su **transparencia** de 0 % (fondo opaco) a 100 % (solo iconos) y activar o desactivar el **texto** de las etiquetas.
- **Atajos estáticos** al mantener pulsado el icono de la app: siguiente fondo, cambiar álbum y copia de seguridad.
- **Mosaico de ajustes rápidos** («Siguiente») que aplica el siguiente fondo.
- La actividad de cambio de álbum es translúcida y compacta, pensada para usarse desde el widget o los atajos.

### Interfaz personalizable

La sección **Ajustes → Apariencia** permite personalizar la interfaz más allá de un único color de acento:

- Tema **Sistema**, **Claro** u **Oscuro**.
- **Color dinámico Material You** en Android 12 o superior.
- **Tono de acento personalizado** con deslizador (0–360°) y ocho muestras predefinidas.
- **Modo AMOLED** con negro puro en tema oscuro.
- **Bordes:** Suaves, Redondeados o Compactos.
- **Cuadrícula de álbumes:** 2 o 3 columnas.
- Restablecimiento de toda la apariencia con un toque.

La interfaz está construida con Jetpack Compose y Material 3.

### Copia de seguridad y restauración

- **Crear copia:** genera un único archivo ZIP con `backup.json`, los álbumes y fotos originales, los fondos recortados y las preferencias (`shared_prefs/localwall_prefs.xml`).
- **Restaurar:** selecciona un ZIP desde el selector de archivos. La restauración se prepara y se aplica al reiniciar el proceso de la app; al volver a abrir LocalWall, los álbumes, fotos y ajustes quedan restaurados.
- El formato de copia es abierto y sencillo de inspeccionar: JSON para los metadatos y las imágenes JPEG originales.

## Privacidad y permisos

- **Sin conexión:** LocalWall no declara el permiso `INTERNET`.
- **Sin anuncios, rastreadores ni telemetría.**
- **Permiso principal:** `android.permission.SET_WALLPAPER`, necesario para cambiar el fondo de pantalla.
- **Permisos internos de WorkManager:** la rotación programada utiliza WorkManager, que declara `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `ACCESS_NETWORK_STATE` (solo consulta el estado de red; no concede acceso a Internet) y `FOREGROUND_SERVICE`. No se emplean para rastreo ni publicidad.
- Todos los datos (álbumes, imágenes y preferencias) permanecen en el almacenamiento privado de la app.
- Las copias de seguridad solo se escriben en la ubicación que elijas mediante el selector de archivos del sistema.

## Compilación

### Requisitos

- JDK 17 o superior (probado con JDK 21).
- Android SDK con la plataforma 35 y Build Tools 35.0.0.
- Gradle se descarga mediante el wrapper incluido (`./gradlew`).

### Depuración

```bash
export JAVA_HOME=/ruta/al/jdk
export ANDROID_HOME=/ruta/al/android-sdk
./gradlew assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

También puedes indicar la ruta del SDK en `local.properties`:

```properties
sdk.dir=/ruta/al/android-sdk
```

### Release

```bash
./gradlew assembleRelease
```

Sin `keystore.properties`, Gradle genera un APK release sin firmar (adecuado para F-Droid, que compila y firma desde el código fuente). Para firmar localmente, crea un `keystore.properties` en la raíz del proyecto (está ignorado por Git):

```properties
storeFile=/ruta/fuera/del/repo/localwall-release.jks
storePassword=...
keyAlias=localwall
keyPassword=...
```

El archivo `keystore.properties`, los `.jks`/`.keystore` y los APK están incluidos en `.gitignore`.

## Estructura del proyecto

```text
app/src/main/java/app/localwall/hdanlabs/android/
├── MainActivity.kt, AlbumSwitchActivity.kt, ShortcutNextActivity.kt, LocalWallTileService.kt
├── LocalWallApp.kt
├── data/
│   ├── Models.kt          # modelos de álbumes, imágenes y ajustes
│   ├── Prefs.kt           # SharedPreferences + StateFlow
│   ├── AlbumStore.kt      # persistencia de álbumes e imágenes
│   └── BackupManager.kt   # creación, preparación y restauración de copias ZIP
├── wallpaper/
│   ├── WallpaperEngine.kt # renderizado, recorte, efectos y aplicación del fondo
│   ├── ImageCrop.kt       # recorte interactivo a tamaño de pantalla
│   ├── RotationScheduler.kt
│   └── RotationWorker.kt
├── widget/
│   ├── LocalWallWidgetProvider.kt # proveedores de los widgets y acciones
│   ├── WidgetViews.kt             # layouts, PendingIntents y actualización
│   ├── WidgetPrefs.kt             # transparencia por widget
│   └── WidgetConfigActivity.kt    # configuración de transparencia
└── ui/
    ├── MainViewModel.kt, LocalWallRoot.kt, ImageLoader.kt
    ├── components/Common.kt
    ├── screens/           # Inicio, Álbumes, detalle, editor de recorte, Copia, Ajustes, Apariencia, Efectos
    └── theme/Theme.kt

fastlane/metadata/android/
├── en-US/                 # título, descripciones, changelog y capturas
└── es-ES/
```

## Dependencias

Solo se utilizan bibliotecas con licencias permisivas (Apache 2.0), entre otras:

- Kotlin, Kotlin Coroutines
- Jetpack Compose (UI, Foundation, Material 3, Material Icons Extended)
- AndroidX Core KTX, Activity Compose, Lifecycle y ViewModel Compose
- WorkManager

No se incluyen servicios de Google Play, dependencias propietarias ni bibliotecas de rastreo.

## Apoyar el proyecto

Si LocalWall te resulta útil, puedes invitar un café al desarrollador en [ko-fi.com/danthe100](https://ko-fi.com/danthe100). La app también incluye un botón **«Apoyar en Ko-fi»** en Inicio y Ajustes.

## Publicación

El directorio `fastlane/metadata/android/` contiene título, descripciones, changelog y capturas en inglés (`en-US`) y español (`es-ES`). La categoría de la ficha es Personalización; en F-Droid se corresponde con `Wallpaper` (y opcionalmente `Theming`).

## Licencia

Consulta el archivo [LICENSE](LICENSE) para el texto completo de la Licencia Pública General GNU v3.0 o posterior.
