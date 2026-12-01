# Wurf para Linux Mint

> **Nota:** esta versión de Linux está basada en una versión anterior de Wurf y no está a la par de Android. Puede faltar alguna función o corrección.

Reproductor de música y vídeo local con la misma estética que la versión Android:
biblioteca propia, portadas, listas de reproducción, reproducción en segundo
plano (la ventana se puede minimizar), ecualizador de 10 bandas, cola, aleatorio,
repetir, velocidad y temporizador. Los MP4 se ven dentro de la misma ventana.

## Requisitos

Linux Mint 22 o similar con:

- Python 3 con PyGObject y GTK 3 (`python3-gi`, `gir1.2-gtk-3.0`).
- GStreamer 1.0 con `gstreamer1.0-plugins-base/good/bad/ugly` y
  `gstreamer1.0-gtk3` (para incrustar el vídeo en la ventana).
- `ffmpeg`/`ffprobe` para leer etiquetas y extraer portadas.

En Mint vienen instalados por defecto. Si falta algo:

```bash
sudo apt install python3-gi gir1.2-gtk-3.0 gstreamer1.0-plugins-good \
    gstreamer1.0-plugins-bad gstreamer1.0-plugins-ugly gstreamer1.0-gtk3 ffmpeg
```

## Instalar

```bash
cd Linux
bash "Instalar Wurf.sh"
```

O ejecuta `./Wurf` (sin instalar) desde esa misma carpeta.

Crea el lanzador en el menú de aplicaciones y en el escritorio. No necesita
permisos de administrador.

## Uso

- Abre Wurf desde el menú o el icono del escritorio.
- La primera vez elige idioma y añade una carpeta de música (o archivos sueltos).
- Los ajustes, la biblioteca y la última pista se guardan en
  `~/.local/share/wurf/`.
- Las portadas extraídas se guardan en `~/.cache/wurf/art/`.
- Las listas están en la barra lateral (Listas). Crea una y añade canciones
  desde el menú de tres puntos de cada canción.
- Los MP4 y otros vídeos compatibles se abren en la página de vídeo, dentro de
  la misma ventana. El audio sigue sonando si cambias de página.
- El ecualizador está en Ajustes → Ecualizador; los cambios se aplican en vivo.
- El botón `1×` de la barra cambia la velocidad de reproducción.
- Las teclas multimedia funcionan mediante MPRIS (Cinnamon, GNOME, KDE).

## Atajos

- Doble clic (o clic) en una canción: reproducir.
- Botón derecho no está implementado; usa el menú de tres puntos de cada fila.
- Barra inferior: aleatorio, anterior, reproducir/pausar, siguiente, repetir,
  velocidad, progreso, volumen, cola y temporizador.

## Desinstalar

```bash
rm -rf ~/.local/opt/wurf ~/.local/share/applications/wurf.desktop \
       ~/.local/share/icons/hicolor/256x256/apps/wurf.png \
       ~/Escritorio/Wurf.desktop
```

Los ajustes y la biblioteca, si también quieres borrarlos, están en
`~/.local/share/wurf/`; las portadas en `~/.cache/wurf/`.
