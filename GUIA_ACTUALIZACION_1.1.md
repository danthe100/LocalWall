# Guía para publicar LocalWall 1.1

Esta guía resume cómo revisar, compilar, probar y publicar la versión **1.1** (`versionCode 2`) en GitHub y F-Droid.

## Cambios incluidos en 1.1

- La opción **Recortar** abre la galería del dispositivo (con selector del sistema como respaldo).
- Widget **1×1 Siguiente fondo**.
- Widget **1×1 Cambiar álbum**.
- Widget combinado **3×1 Fondo y álbum** con los dos accesos.
- Colores dinámicos **Material You** en Android 12 o superior y paleta Material de respaldo en versiones anteriores.
- **Transparencia configurable** por widget (0–100 %) tocando «Reconfigurar» en el lanzador o al añadirlo.
- Opción para **mostrar u ocultar el texto** de las etiquetas de cada widget.
- `versionName = "1.1"` y `versionCode = 2`.
- Changelogs `fastlane/metadata/android/es-ES/changelogs/2.txt` y `en-US/changelogs/2.txt`.

## 1. Revisar los cambios locales

Desde la raíz del proyecto:

```bash
cd /home/dante/Proyectos/LocalWall
git status
git diff
```

Comprueba que no se está incluyendo ningún archivo sensible:

- No deben aparecer `keystore.properties`, `*.jks`, `*.keystore`, `*.apk` ni `local.properties`.
- El APK y el keystore ya están ignorados por `.gitignore`.

## 2. Compilar y probar en depuración

Ajusta las rutas de tu JDK y SDK:

```bash
export JAVA_HOME=/home/dante/.local/jdk-21
export ANDROID_HOME=/home/dante/Android/Sdk

./gradlew clean assembleDebug
```

Instala en el dispositivo conectado por ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Comprobaciones recomendadas en el dispositivo:

1. Abre **LocalWall → Álbumes → Recortar** y verifica que se abre la galería.
2. Mantén pulsado el escritorio → **Widgets** → busca **LocalWall**. Deben aparecer:
   - `LocalWall · Cambiar álbum` (1×1)
   - `LocalWall · Siguiente fondo` (1×1)
   - `LocalWall · Fondo y álbum` (3×1)
3. Añade los tres widgets y prueba:
   - El botón de siguiente fondo cambia el fondo.
   - El botón de álbum abre el selector de álbum.
   - El widget combinado ejecuta ambas acciones.
   - Al añadir o reconfigurar un widget aparece la pantalla **Personalizar widget** con el deslizador de transparencia y el interruptor **Mostrar texto**; guarda ambos valores por widget.
4. En Android 12 o superior, cambia el fondo del sistema y comprueba que los widgets adaptan sus colores.
5. Comprueba también el modo claro/oscuro si puedes.

Si el dispositivo ya tiene instalada una versión con el mismo `versionCode`, instala con:

```bash
adb install -r -d app/build/outputs/apk/debug/app-debug.apk
```

## 3. Preparar la versión release

Con `keystore.properties` configurado fuera del repositorio:

```bash
./gradlew clean assembleRelease
```

Crea la carpeta de distribución y copia el APK con el nombre de la versión:

```bash
mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk dist/LocalWall-1.1-release.apk
```

Verifica la firma antes de publicar:

```bash
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --print-certs dist/LocalWall-1.1-release.apk
```

Si no usas keystore local, Gradle generará un APK release sin firmar (válido para que F-Droid lo compile y firme desde el código fuente).

## 4. Hacer el commit y crear el tag

Revisa una última vez el estado y añade solo los archivos del proyecto:

```bash
git status
git add app fastlane README.md GUIA_ACTUALIZACION_1.1.md
git commit -m "LocalWall 1.1: widgets 1x1, Material You y transparencia"
```

Crea el tag anotado de la versión:

```bash
git tag -a v1.1 -m "LocalWall 1.1"
```

Comprueba el tag y el commit:

```bash
git log --oneline -3
git show --stat v1.1
```

## 5. Subir a GitHub

```bash
git push origin main
git push origin v1.1
```

Si el remoto no está configurado:

```bash
git remote add origin https://github.com/danthe100/LocalWall.git
git push -u origin main
git push origin v1.1
```

## 6. Publicar la release en GitHub

Opción con la web de GitHub:

1. Entra en el repositorio → **Releases → New release**.
2. Selecciona el tag `v1.1`.
3. Título: `LocalWall 1.1`.
4. Adjunta `dist/LocalWall-1.1-release.apk`.
5. Publica la release.

Opción con `gh`:

```bash
gh release create v1.1 dist/LocalWall-1.1-release.apk \
  --title "LocalWall 1.1" \
  --notes "Recortar abre la galería. Nuevos widgets 1×1, widget combinado, colores Material You y transparencia configurable."
```

No subas el APK con Git; debe ir solo adjunto a la release.

## 7. F-Droid

F-Droid detectará la nueva versión a partir de:

- `versionCode 2` en `app/build.gradle.kts`.
- `versionName "1.1"`.
- El tag `v1.1` subido a GitHub.
- Los changelogs:
  - `fastlane/metadata/android/es-ES/changelogs/2.txt`
  - `fastlane/metadata/android/en-US/changelogs/2.txt`

Si F-Droid tardara en detectar el tag, comprueba que la release sea pública y que el tag apunte al commit que contiene `versionCode = 2`. Después, desde la ficha de F-Droid o desde su repositorio de solicitudes, puedes pedir la actualización o esperar el ciclo automático.

## 8. Verificación final

```bash
git status
git log --oneline --decorate -5
git ls-remote --tags origin
```

El árbol debe quedar limpio, `main` apuntando al commit de la versión y `v1.1` publicado en GitHub.
