# Wurf

Reproductor de música y vídeo local, sin cuentas, sin nube y sin permiso de
Internet.

Wurf nace como una alternativa sencilla para escuchar tu propia biblioteca:
archivos MP3, M4A, FLAC, OGG/Opus, WAV y vídeo MP4. La música sigue sonando en
segundo plano y con la pantalla bloqueada.

## Estado

Beta cerrada. La versión Android está firmada y compila; la versión Linux
funciona con Python, GTK3 y GStreamer. No es todavía un lanzamiento público ni
una alternativa completa a Spotify.

## Estructura

```
android/   Aplicación Android nativa
           Kotlin + Jetpack Compose + Media3
linux/     Aplicación de escritorio Linux
           Python 3 + GTK3 + GStreamer
```

## Android

Requisitos para compilar:

- JDK 21
- Android SDK con platform 36 y build-tools 36.0.0
- Gradle Wrapper incluido en el repositorio

```bash
cd android
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME="$HOME/android-sdk"
./gradlew assembleDebug
```

El APK de depuración queda en `android/app/build/outputs/apk/debug/`.

La compilación de release necesita tu propia firma. El proyecto lee
`~/.wurf-signing/keystore.properties` o la ruta indicada en
`WURF_SIGNING_PROPERTIES`. Ese archivo no está en el repositorio y nunca debe
subirse.

Funciones actuales:

- Biblioteca local mediante MediaStore y SAF.
- Búsqueda, artistas, álbumes, carpetas y favoritas.
- Reproducción en segundo plano y con pantalla bloqueada.
- Cola, aleatorio, repetir, temporizador y velocidad.
- Ecualizador por sesión de audio.
- Listas de reproducción con creación, edición y aleatorio sin repetición.
- Vídeo MP4 dentro de la app.
- Fondos e interfaz personalizables.
- Español e inglés.
- Copia de seguridad en JSON.
- Widget de reproducción.

## Linux

> **Aviso:** la versión Linux está basada en una versión anterior de Wurf y no está a la par de la versión Android. Puede no tener las mismas funciones ni las últimas correcciones.

Requiere Python 3, PyGObject/GTK3, GStreamer 1.0, `gstreamer1.0-gtk3` y `dbus`.
En Linux Mint o Ubuntu:

```bash
sudo apt install python3-gi python3-gst-1.0 gir1.2-gtk-3.0 \
  gstreamer1.0-plugins-base gstreamer1.0-plugins-good \
  gstreamer1.0-plugins-bad gstreamer1.0-gtk3
```

Para ejecutar sin instalar:

```bash
cd linux
./Wurf
```

Para instalar en el usuario:

```bash
cd linux
bash "Instalar Wurf.sh"
```

La instalación copia la app a `~/.local/opt/wurf`, crea el lanzador
`~/.local/share/applications/wurf.desktop` y el icono correspondiente.

Funciones actuales:

- Biblioteca local y reproducción con GStreamer.
- Listas de reproducción y aleatorio.
- Vídeo MP4 embebido con `gtksink`, en la misma ventana.
- Ecualizador de 10 bandas.
- Velocidad de reproducción.
- Control MPRIS para teclas multimedia.
- Español e inglés.
- Fondos y acentos personalizables.

## Privacidad

Wurf no pide permiso de Internet en Android. No hay cuentas, analítica,
telemetría ni servidor. La biblioteca y los ajustes se guardan en el dispositivo.

## Créditos

Creador: Gerardo Ernesto Morataya Bernabe.

Marketing: Polaya.

## Licencia

MIT. Consulta [LICENSE](LICENSE).
