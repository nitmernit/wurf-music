# Wurf para Android

Aplicación nativa en Kotlin, Jetpack Compose y Media3.

- Android 10 o superior (`minSdk 29`).
- Sin permiso de Internet.
- Biblioteca local por MediaStore o SAF.
- Reproducción en segundo plano y pantalla bloqueada.
- Música y vídeo MP4.
- Listas, aleatorio, cola, ecualizador y temporizador.
- Copia de seguridad y widget.

## Compilar

Requisitos: JDK 21, Android SDK platform 36 y build-tools 36.0.0.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME="$HOME/android-sdk"
./gradlew assembleDebug
```

APK de depuración:

```
app/build/outputs/apk/debug/app-debug.apk
```

Para release necesitas tu propia firma. El proyecto lee
`~/.wurf-signing/keystore.properties` o la ruta de `WURF_SIGNING_PROPERTIES`.
Sin ese archivo, el release se compila sin firmar.

No subas el keystore, `keystore.properties`, `local.properties` ni la carpeta
`build/` al repositorio.

## Instalar

Copia el APK al teléfono, ábrelo y permite instalar aplicaciones desconocidas.
La app pide permiso de audio; si lo niegas, puedes elegir archivos o carpetas con
el selector del sistema.

## Privacidad

No hay cuentas, analítica, telemetría ni servidor. Los ajustes y la biblioteca
se guardan en el dispositivo.
