"""Wurf - interfaz GTK3 para Linux Mint."""

from __future__ import annotations

import math
import os
import random
import shutil
import subprocess
import sys
import time
from pathlib import Path

import cairo
import gi

gi.require_version("Gtk", "3.0")
gi.require_version("Gdk", "3.0")
gi.require_version("GdkPixbuf", "2.0")
from gi.repository import Gdk, GdkPixbuf, GLib, Gtk, Pango  # noqa: E402

from core import (  # noqa: E402
    APP_NAME, APP_ID, AUDIO_EXT, CACHE_DIR, DATA_DIR, EQ_FREQS, EQ_PRESETS, VERSION,
    Library, Player, Settings, Track, setup_mpris,
)

ASSETS = Path(__file__).resolve().parent / "assets"
LOGO_WIDE = ASSETS / "wurf_logo_wide.png"
ICON = ASSETS / "wurf_icon.png"

LANGS = {
    "es": {
        "app_name": "Wurf",
        "nav_home": "Inicio",
        "nav_search": "Buscar",
        "nav_library": "Biblioteca",
        "nav_playlists": "Listas",
        "nav_settings": "Ajustes",
        "greeting_morning": "Buenos días",
        "greeting_afternoon": "Buenas tardes",
        "greeting_evening": "Buenas noches",
        "continue": "Continuar escuchando",
        "recent": "Reproducido recientemente",
        "made_for_you": "Hecho para ti",
        "your_library": "Tu biblioteca",
        "see_all": "Ver todo",
        "songs": "{n} canciones",
        "songs_tab": "Canciones",
        "albums": "Álbumes",
        "artists": "Artistas",
        "favorites": "Favoritas",
        "add_music": "Añadir música",
        "add_folder": "Elegir carpeta",
        "add_files": "Elegir archivos",
        "rescan": "Volver a buscar",
        "remove": "Quitar",
        "remove_library": "Quitar de la biblioteca",
        "search_placeholder": "Busca canciones, álbumes, artistas",
        "search_title": "Busca en tu música",
        "search_sub": "Todo lo que añadas se queda en este equipo.",
        "no_results": "Sin resultados para «{q}»",
        "shuffle_all": "Aleatorio de la biblioteca",
        "shuffle_all_sub": "Todas las canciones, en orden aleatorio",
        "favorites_mix": "Mezcla de favoritas",
        "favorites_mix_sub": "Solo las canciones que te gustan",
        "random_mix": "Sorpréndeme",
        "random_mix_sub": "20 canciones al azar",
        "empty_title": "Tu biblioteca está vacía",
        "empty_sub": "Elige una carpeta o archivos y empieza a escuchar. Nada sale de tu equipo.",
        "play": "Reproducir",
        "pause": "Pausar",
        "next": "Siguiente",
        "previous": "Anterior",
        "shuffle": "Aleatorio",
        "speed": "Velocidad",
        "repeat": "Repetir",
        "repeat_one": "Repetir una",
        "repeat_off": "No repetir",
        "queue": "A continuación",
        "queue_empty": "No hay nada en la cola",
        "sleep_timer": "Temporizador",
        "sleep_off": "Desactivado",
        "minutes": "{n} min",
        "equalizer": "Ecualizador",
        "settings": "Ajustes",
        "appearance": "Apariencia",
        "language": "Idioma",
        "accent_color": "Color de acento",
        "wallpaper": "Fondo de pantalla",
        "wallpaper_title": "Imagen de fondo",
        "wallpaper_sub": "Desde tu galería",
        "wallpaper_none": "Sin imagen",
        "choose_image": "Elegir imagen",
        "change_image": "Cambiar",
        "background_dim": "Oscurecer",
        "audio": "Audio",
        "playback": "Reproducción",
        "library": "Biblioteca",
        "about": "Acerca de",
        "credits": "Créditos",
        "creator": "Creador",
        "marketing": "Marketing",
        "version": "Versión",
        "privacy": "Privacidad",
        "privacy_text": "Wurf nunca sube tu música. Todo se queda en tu equipo.",
        "eq_enable": "Activar ecualizador",
        "eq_enable_sub": "Se aplica a la reproducción actual",
        "eq_presets": "Presets",
        "eq_flat": "Plano",
        "eq_rock": "Rock",
        "eq_pop": "Pop",
        "eq_jazz": "Jazz",
        "eq_classical": "Clásica",
        "eq_electronic": "Electrónica",
        "eq_vocal": "Vocal",
        "eq_bass": "Graves",
        "eq_reset": "Restablecer",
        "eq_hint": "Los cambios se aplican al instante.",
        "favorites_empty": "Toca el corazón de una canción para guardarla aquí.",
        "playlists_title": "Tus listas",
        "playlists_sub": "Agrupa canciones para cada momento.",
        "playlist_new": "Nueva lista",
        "playlist_name": "Nombre de la lista",
        "playlist_create": "Crear lista",
        "playlist_empty": "Todavía no tienes listas. Crea una y añade canciones desde el menú de cada canción.",
        "playlist_songs": "{n} canciones",
        "playlist_add": "Añadir a lista",
        "playlist_add_title": "Añadir a lista",
        "playlist_choose": "Elige una lista",
        "playlist_or_new": "o crea una nueva",
        "playlist_added": "Añadido a «{name}»",
        "playlist_created": "Lista «{name}» creada",
        "playlist_rename": "Renombrar lista",
        "playlist_rename_title": "Renombrar lista",
        "playlist_delete": "Eliminar lista",
        "playlist_delete_confirm": "¿Eliminar la lista «{name}»? Las canciones no se borran.",
        "playlist_remove_song": "Quitar de la lista",
        "playlist_play_shuffled": "Aleatorio sin repetir",
        "playlist_no_tracks": "Esta lista está vacía. Añade canciones desde el menú de cada canción.",
        "playlist_name_empty": "Escribe un nombre para la lista.",
        "playlist_exists": "Ya existe una lista con ese nombre.",
        "unknown_artist": "Artista desconocido",
        "unknown_album": "Álbum desconocido",
        "scanning": "Buscando música… {done}/{total}",
        "scan_done": "{n} canciones en tu biblioteca",
        "folder": "Carpeta",
        "file": "Archivo",
        "volume": "Volumen",
        "sleep_set": "La reproducción se detendrá en {n} minutos",
        "sleep_cancelled": "Temporizador desactivado",
        "welcome_title": "Toda tu música. Sin anuncios.",
        "welcome_sub": "Wurf reproduce los archivos de tu equipo, con ecualizador y controles de escritorio.",
        "welcome_language": "Elige tu idioma",
        "welcome_add": "Añadir carpeta de música",
        "welcome_start": "Empezar",
        "no_folders": "No hay carpetas añadidas.",
        "folder_added": "Carpeta añadida",
        "files_added": "{n} archivos añadidos",
        "library_count": "{n} canciones",
        "play_all": "Reproducir todo",
        "back": "Atrás",
        "now_playing": "Reproduciendo ahora",
        "nothing_playing": "Nada en reproducción",
        "error_play": "No se pudo reproducir esta canción",
        "settings_library": "Carpetas de música",
        "manual_files": "{n} archivos añadidos sueltos",
        "open_folder": "Abrir carpeta",
        "playing_from": "Reproduciendo desde tu biblioteca",
        "app_subtitle": "Reproductor local",
        "cancel": "Cancelar",
        "close": "Cerrar",
    },
    "en": {
        "app_name": "Wurf",
        "nav_home": "Home",
        "nav_search": "Search",
        "nav_library": "Library",
        "nav_playlists": "Playlists",
        "nav_settings": "Settings",
        "greeting_morning": "Good morning",
        "greeting_afternoon": "Good afternoon",
        "greeting_evening": "Good evening",
        "continue": "Continue listening",
        "recent": "Recently played",
        "made_for_you": "Made for you",
        "your_library": "Your library",
        "see_all": "See all",
        "songs": "{n} songs",
        "songs_tab": "Songs",
        "albums": "Albums",
        "artists": "Artists",
        "favorites": "Favorites",
        "add_music": "Add music",
        "add_folder": "Choose folder",
        "add_files": "Choose files",
        "rescan": "Rescan library",
        "remove": "Remove",
        "remove_library": "Remove from library",
        "search_placeholder": "Search songs, albums, artists",
        "search_title": "Search your music",
        "search_sub": "Everything you add stays on this device.",
        "no_results": "No results for “{q}”",
        "shuffle_all": "Library shuffle",
        "shuffle_all_sub": "Every song, random order",
        "favorites_mix": "Favorites mix",
        "favorites_mix_sub": "Only the songs you love",
        "random_mix": "Surprise me",
        "random_mix_sub": "20 random songs",
        "empty_title": "Your library is empty",
        "empty_sub": "Pick a folder or some files and start listening. Nothing leaves your device.",
        "play": "Play",
        "pause": "Pause",
        "next": "Next",
        "previous": "Previous",
        "shuffle": "Shuffle",
        "speed": "Speed",
        "repeat": "Repeat",
        "repeat_one": "Repeat one",
        "repeat_off": "Repeat off",
        "queue": "Up next",
        "queue_empty": "Nothing queued",
        "sleep_timer": "Sleep timer",
        "sleep_off": "Off",
        "minutes": "{n} min",
        "equalizer": "Equalizer",
        "settings": "Settings",
        "appearance": "Appearance",
        "language": "Language",
        "accent_color": "Accent color",
        "wallpaper": "Wallpaper",
        "wallpaper_title": "Background image",
        "wallpaper_sub": "From your gallery",
        "wallpaper_none": "No image",
        "choose_image": "Choose image",
        "change_image": "Change",
        "background_dim": "Darken",
        "audio": "Audio",
        "playback": "Playback",
        "library": "Library",
        "about": "About",
        "credits": "Credits",
        "creator": "Creator",
        "marketing": "Marketing",
        "version": "Version",
        "privacy": "Privacy",
        "privacy_text": "Wurf never uploads your music. Everything stays on your device.",
        "eq_enable": "Enable equalizer",
        "eq_enable_sub": "Applies to the current playback",
        "eq_presets": "Presets",
        "eq_flat": "Flat",
        "eq_rock": "Rock",
        "eq_pop": "Pop",
        "eq_jazz": "Jazz",
        "eq_classical": "Classical",
        "eq_electronic": "Electronic",
        "eq_vocal": "Vocal",
        "eq_bass": "Bass",
        "eq_reset": "Reset",
        "eq_hint": "Changes apply instantly.",
        "favorites_empty": "Tap the heart on any song to keep it here.",
        "playlists_title": "Your playlists",
        "playlists_sub": "Group songs for every moment.",
        "playlist_new": "New playlist",
        "playlist_name": "Playlist name",
        "playlist_create": "Create playlist",
        "playlist_empty": "No playlists yet. Create one and add songs from each song's menu.",
        "playlist_songs": "{n} songs",
        "playlist_add": "Add to playlist",
        "playlist_add_title": "Add to playlist",
        "playlist_choose": "Choose a playlist",
        "playlist_or_new": "or create a new one",
        "playlist_added": "Added to “{name}”",
        "playlist_created": "Playlist “{name}” created",
        "playlist_rename": "Rename playlist",
        "playlist_rename_title": "Rename playlist",
        "playlist_delete": "Delete playlist",
        "playlist_delete_confirm": "Delete “{name}”? Songs are not deleted.",
        "playlist_remove_song": "Remove from playlist",
        "playlist_play_shuffled": "Shuffle without repeats",
        "playlist_no_tracks": "This playlist is empty. Add songs from each song's menu.",
        "playlist_name_empty": "Type a playlist name.",
        "playlist_exists": "A playlist with that name already exists.",
        "unknown_artist": "Unknown artist",
        "unknown_album": "Unknown album",
        "scanning": "Scanning your music… {done}/{total}",
        "scan_done": "{n} songs in your library",
        "folder": "Folder",
        "file": "File",
        "volume": "Volume",
        "sleep_set": "Playback will stop in {n} minutes",
        "sleep_cancelled": "Sleep timer off",
        "welcome_title": "All your music. No ads.",
        "welcome_sub": "Wurf plays the files stored on your computer, with an equalizer and desktop controls.",
        "welcome_language": "Choose your language",
        "welcome_add": "Add music folder",
        "welcome_start": "Get started",
        "no_folders": "No folders added yet.",
        "folder_added": "Folder added",
        "files_added": "{n} files added",
        "library_count": "{n} songs",
        "play_all": "Play all",
        "back": "Back",
        "now_playing": "Now playing",
        "nothing_playing": "Nothing playing",
        "error_play": "This song could not be played",
        "settings_library": "Music folders",
        "manual_files": "{n} loose files added",
        "open_folder": "Open folder",
        "playing_from": "Playing from your library",
        "app_subtitle": "Local player",
        "cancel": "Cancel",
        "close": "Close",
    },
}


def fmt_time(seconds: float) -> str:
    seconds = max(0, int(seconds))
    minutes, sec = divmod(seconds, 60)
    hours, minutes = divmod(minutes, 60)
    if hours:
        return f"{hours}:{minutes:02d}:{sec:02d}"
    return f"{minutes}:{sec:02d}"


def rounded_rect(cr, x, y, w, h, r):
    r = max(0, min(r, w / 2, h / 2))
    cr.new_sub_path()
    cr.arc(x + w - r, y + r, r, -math.pi / 2, 0)
    cr.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
    cr.arc(x + r, y + h - r, r, math.pi / 2, math.pi)
    cr.arc(x + r, y + r, r, math.pi, 3 * math.pi / 2)
    cr.close_path()


PALETTE = [
    ((47, 93, 98), (12, 27, 29)),
    ((106, 76, 147), (36, 20, 54)),
    ((181, 101, 118), (44, 17, 25)),
    ((58, 99, 81), (15, 31, 24)),
    ((74, 92, 140), (16, 20, 39)),
    ((140, 94, 58), (38, 20, 9)),
    ((62, 124, 140), (11, 31, 35)),
    ((122, 75, 106), (33, 16, 28)),
]


class RoundedImage(Gtk.DrawingArea):
    """Dibuja una portada recortada en esquinas redondeadas."""

    def __init__(self, path=None, width=48, height=None, radius=8, seed="", fit="cover"):
        super().__init__()
        self.radius = radius
        self.seed = seed or "wurf"
        self.fit = fit
        self.pixbuf = None
        self._width = width
        self._height = height or width
        self.set_size_request(self._width, self._height)
        self.connect("draw", self._draw)
        if path:
            self.set_path(path)

    def set_path(self, path):
        self.pixbuf = None
        if path and Path(path).is_file():
            try:
                self.pixbuf = GdkPixbuf.Pixbuf.new_from_file_at_scale(
                    str(path), self._width * 2, self._height * 2, True
                )
            except Exception:
                self.pixbuf = None
        self.queue_draw()

    def _draw(self, widget, cr):
        width = widget.get_allocated_width()
        height = widget.get_allocated_height()
        cr.save()
        rounded_rect(cr, 0, 0, width, height, self.radius)
        cr.clip()
        if self.pixbuf is not None:
            pw, ph = self.pixbuf.get_width(), self.pixbuf.get_height()
            if self.fit == "contain":
                scale = min(width / pw, height / ph)
                dw, dh = pw * scale, ph * scale
                cr.translate((width - dw) / 2, (height - dh) / 2)
                cr.scale(scale, scale)
                Gdk.cairo_set_source_pixbuf(cr, self.pixbuf, 0, 0)
                cr.paint()
            else:
                scale = max(width / pw, height / ph)
                dw, dh = pw * scale, ph * scale
                cr.translate((width - dw) / 2, (height - dh) / 2)
                cr.scale(scale, scale)
                Gdk.cairo_set_source_pixbuf(cr, self.pixbuf, 0, 0)
                cr.paint()
        else:
            idx = abs(hash(self.seed)) % len(PALETTE)
            a, b = PALETTE[idx]
            gradient = cairo.LinearGradient(0, 0, width, height)
            gradient.add_color_stop_rgb(0, a[0] / 255, a[1] / 255, a[2] / 255)
            gradient.add_color_stop_rgb(1, b[0] / 255, b[1] / 255, b[2] / 255)
            cr.set_source(gradient)
            cr.rectangle(0, 0, width, height)
            cr.fill()
            # Glifo de ecualizador dibujado (no depende de fuentes)
            cr.set_source_rgba(1, 1, 1, 0.30)
            bar_w = max(2.5, width * 0.055)
            gap = max(2.0, width * 0.045)
            total = 3 * bar_w + 2 * gap
            x0 = (width - total) / 2
            center_y = height / 2
            for i, rel in enumerate((0.42, 0.66, 0.52)):
                bar_h = height * rel
                rounded_rect(cr, x0 + i * (bar_w + gap), center_y - bar_h / 2, bar_w, bar_h, bar_w / 2)
                cr.fill()
        cr.restore()
        return False


CSS_TEMPLATE = b"""
window { background-color: #0B0B0D; color: #F3F3F5; }
.sidebar { background-color: #08080A; }
.page-title { font-size: 26px; font-weight: 800; color: #FFFFFF; }
.greeting { font-size: 30px; font-weight: 800; color: #FFFFFF; }
.section { font-size: 19px; font-weight: 700; color: #FFFFFF; }
.dim { color: #9C9CA8; font-size: 12px; }
.dim2 { color: #7E7E8A; font-size: 11px; }
.track-title { font-size: 14px; font-weight: 600; color: #F3F3F5; }
.track-sub { font-size: 12px; color: #9C9CA8; }
list { background-color: transparent; }
list row { background-color: transparent; background-image: none; color: #F3F3F5; }
list row:hover { background-color: #17171D; }
list row:selected { background-color: #17171D; }
list row.current { background-color: rgba(61, 219, 132, 0.10); }
.current .track-title { color: @ACCENT@; }
.nav-btn { background: transparent; border: none; padding: 10px 14px; border-radius: 10px; color: #A7A7B2; font-weight: 600; }
.nav-btn:hover { background-color: #17171C; color: #FFFFFF; }
.nav-btn.active { background-color: @ACCENT_SOFT@; color: @ACCENT@; }
.card { background-color: #141418; border-radius: 14px; }
.card-btn { background: transparent; border: none; padding: 10px; border-radius: 14px; }
.card-btn:hover { background-color: #17171D; }
.chip { background-color: #15151A; color: #B9B9C3; border-radius: 999px; padding: 6px 14px; border: 1px solid #232329; font-size: 12px; font-weight: 600; }
.chip:hover { background-color: #1E1E25; color: #FFFFFF; }
.chip.active { background-color: @ACCENT@; color: @ON_ACCENT@; border-color: @ACCENT@; }
.icon-btn { background: transparent; border: none; padding: 6px; border-radius: 8px; color: #C9C9D2; }
.icon-btn:hover { background-color: #1D1D24; color: #FFFFFF; }
.icon-btn.active { color: @ACCENT@; }
.play-btn { background-color: @ACCENT@; color: @ON_ACCENT@; border-radius: 999px; border: none; min-width: 42px; min-height: 42px; }
.play-btn:hover { background-color: @ACCENT_HOVER@; }
.fav-on { color: @ACCENT@; font-size: 18px; }
.fav-off { color: #8A8A95; font-size: 18px; }
.player { background-color: #0E0E12; border-top: 1px solid #1E1E24; padding: 10px 14px; }
.player-title { font-size: 14px; font-weight: 700; color: #FFFFFF; }
.player-sub { font-size: 12px; color: #9C9CA8; }
.pill { background-color: #1B1B22; border-radius: 999px; padding: 8px 14px; color: #EDEDF2; border: none; font-weight: 600; }
.pill:hover { background-color: #26262F; }
.accent-btn { background-color: @ACCENT@; color: @ON_ACCENT@; border-radius: 999px; padding: 9px 18px; border: none; font-weight: 700; }
.accent-btn:hover { background-color: @ACCENT_HOVER@; }
.mix-icon { background-color: @ACCENT_SOFT@; border-radius: 999px; color: @ACCENT@; }
.settings-card { background-color: #141418; border-radius: 14px; padding: 4px 0; }
.settings-row { padding: 12px 16px; }
.title-lg { font-size: 20px; font-weight: 800; color: #FFFFFF; }
.small-title { font-size: 15px; font-weight: 700; color: #F3F3F5; }
scale trough { background-color: #2A2A32; border-radius: 4px; min-height: 4px; }
scale highlight { background-color: @ACCENT@; border-radius: 4px; }
scale slider { background-color: #FFFFFF; border-radius: 999px; min-width: 12px; min-height: 12px; }
.sidebar-sep { background-color: #1A1A20; min-height: 1px; }
.queue-panel { background-color: #0D0D11; border-left: 1px solid #1E1E24; padding: 12px; }
.welcome-bg { background-color: #0B0B0D; }
.wurf-bg { background-size: cover; background-position: center; background-repeat: no-repeat; }
popover, popover.background { background-color: #17171D; color: #F3F3F5; }
popover label { color: #F3F3F5; }
.video-page { background-color: #05080c; }
.video-stage {
  background-color: #000000;
  border-radius: 16px;
  margin: 4px 18px 18px 18px;
  min-height: 260px;
}
.video-stage widget { background-color: #000000; }
stack, scrolledwindow, viewport { background-color: transparent; }
.swatch-btn { background: transparent; border: 2px solid transparent; padding: 1px; border-radius: 999px; min-width: 32px; min-height: 32px; }
.swatch-btn.selected { border-color: #FFFFFF; }
@BG_RULE@
"""


ACCENTS = {
    "green": ("#3DDB84", "#5AE99B", "#12241B", "#06210F"),
    "blue": ("#5AA9FF", "#7DBBFF", "#12263D", "#06131F"),
    "violet": ("#B388FF", "#C9A8FF", "#241B3D", "#12061F"),
    "orange": ("#FFB86B", "#FFCB8E", "#3A2410", "#241004"),
    "pink": ("#FF8AB3", "#FFA8C6", "#3A1225", "#24060F"),
}


def build_css(accent: str = "green", background: Path | None = None) -> bytes:
    primary, hover, soft, on_accent = ACCENTS.get(accent, ACCENTS["green"])
    css = CSS_TEMPLATE
    for token, value in (
        (b"@ACCENT_HOVER@", hover),
        (b"@ACCENT_SOFT@", soft),
        (b"@ON_ACCENT@", on_accent),
        (b"@ACCENT@", primary),
    ):
        css = css.replace(token, value.encode("utf-8"))
    rule = ""
    if background is not None and Path(background).exists():
        uri = Path(background).resolve().as_uri()
        rule = f'.wurf-bg {{ background-image: url("{uri}"); }}'
    return css.replace(b"@BG_RULE@", rule.encode("utf-8"))


def render_background(source: str, dest: Path, dim: int) -> None:
    """Genera una copia 1920x1080 recortada y oscurecida para el fondo."""
    pix = GdkPixbuf.Pixbuf.new_from_file(source)
    width, height = 1920, 1080
    surface = cairo.ImageSurface(cairo.FORMAT_RGB24, width, height)
    cr = cairo.Context(surface)
    cr.set_source_rgb(0.02, 0.02, 0.03)
    cr.paint()
    pw, ph = pix.get_width(), pix.get_height()
    if pw <= 0 or ph <= 0:
        raise ValueError("imagen vacía")
    scale = max(width / pw, height / ph)
    cr.save()
    cr.translate((width - pw * scale) / 2, (height - ph * scale) / 2)
    cr.scale(scale, scale)
    Gdk.cairo_set_source_pixbuf(cr, pix, 0, 0)
    cr.paint()
    cr.restore()
    alpha = max(0, min(85, int(dim))) / 100
    cr.set_source_rgba(0, 0, 0, alpha)
    cr.rectangle(0, 0, width, height)
    cr.fill()
    dest.parent.mkdir(parents=True, exist_ok=True)
    surface.write_to_png(str(dest))


def hex_rgb(value: str):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) / 255 for i in (0, 2, 4))


class ColorSwatch(Gtk.DrawingArea):
    def __init__(self, color: str):
        super().__init__()
        self.color = color
        self.set_size_request(26, 26)

    def do_draw(self, cr):
        width = self.get_allocated_width()
        height = self.get_allocated_height()
        radius = min(width, height) / 2 - 1
        cr.set_source_rgb(*hex_rgb(self.color))
        cr.arc(width / 2, height / 2, radius, 0, 2 * math.pi)
        cr.fill()
        return False


class WurfWindow(Gtk.ApplicationWindow):
    def __init__(self, app, settings: Settings, library: Library, player: Player):
        super().__init__(application=app, title="Wurf")
        self.settings = settings
        self.library = library
        self.player = player
        self.lang = settings.get("language", "es")
        if self.lang not in LANGS:
            self.lang = "es"
        self.current_page = "home"
        self.library_filter = "songs"
        self.track_rows = []
        self.heart_buttons = {}
        self.sleep_minutes = 0
        self._sleep_source = None
        self._eq_save_source = None
        self._updating_seek = False
        self._updating_eq = False
        self._seek_dragging = False
        self.scan_label = None
        self.stack = None
        self.search_entry = None
        self.search_results = None
        self.home_content = None
        self.library_content = None
        self.settings_content = None
        self._restoring = False
        self.lib_chips = {}
        self.player_art = None
        self.player_title = None
        self.player_sub = None
        self.player_play_btn = None
        self.player_play_img = None
        self.seek_scale = None
        self.time_now = None
        self.time_total = None
        self.volume_scale = None
        self.heart_btn = None
        self.shuffle_btn = None
        self.repeat_btn = None
        self.speed_btn = None
        self.mpris = None
        self._bg_timeout = None
        self.video_sink = None
        self.video_widget = None
        self.video_page = None
        self.video_title = None
        self._video_return_page = "home"
        self.playlists_content = None
        self.set_default_size(1150, 700)
        self.set_size_request(950, 600)
        try:
            self.set_icon_from_file(str(ICON))
        except Exception:
            pass
        self.set_wmclass("wurf", "Wurf")

        self._bg_cache = CACHE_DIR / "background.png"
        bg = self.settings.get("background")
        if not bg or not Path(bg).exists():
            bg = None
            self.settings.data["background"] = None
        else:
            try:
                render_background(bg, self._bg_cache,
                                  int(self.settings.get("background_dim", 55)))
            except Exception:
                bg = None
                self.settings.data["background"] = None
        self._has_bg = bg is not None

        screen = Gdk.Screen.get_default()
        self.css_provider = Gtk.CssProvider()
        self.css_provider.load_from_data(build_css(
            self.settings.get("accent", "green"),
            self._bg_cache if self._has_bg else None,
        ))
        if screen is not None:
            Gtk.StyleContext.add_provider_for_screen(
                screen, self.css_provider, Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION
            )

        self._setup_video_sink()
        self._build_ui()
        self.connect("destroy", self._on_destroy)
        GLib.timeout_add(500, self._tick)
        self.show_all()
        self._restore_session()
        if not self.settings.get("first_run", True) and self.library.all():
            self.library.scan(on_progress=self._scan_progress, on_done=self._scan_done)

    # ------------------------------------------------------------------ texto
    def t(self, key, **kwargs):
        text = LANGS.get(self.lang, LANGS["es"]).get(key, key)
        try:
            return text.format(**kwargs)
        except Exception:
            return text

    def _label(self, text, css=None, xalign=0.0, ellipsize=False, wrap=False, width=None):
        label = Gtk.Label(label=text, xalign=xalign)
        if css:
            label.get_style_context().add_class(css)
        if ellipsize:
            label.set_ellipsize(Pango.EllipsizeMode.END)
            label.set_max_width_chars(40)
        if wrap:
            label.set_line_wrap(True)
            label.set_line_wrap_mode(Pango.WrapMode.WORD_CHAR)
        if width:
            label.set_size_request(width, -1)
        return label

    def _icon_button(self, icon, tooltip, callback, css="icon-btn"):
        button = Gtk.Button()
        button.get_style_context().add_class(css)
        button.set_relief(Gtk.ReliefStyle.NONE)
        button.set_image(Gtk.Image.new_from_icon_name(icon, Gtk.IconSize.BUTTON))
        button.set_tooltip_text(tooltip)
        button.connect("clicked", lambda *_: callback())
        return button

    def _setup_video_sink(self):
        """Crea un sink GTK embebible para que el vídeo no abra otra ventana."""
        try:
            import gi as _gi
            _gi.require_version("Gst", "1.0")
            from gi.repository import Gst
            sink = Gst.ElementFactory.make("gtksink", "wurf-gtk-video")
            if sink is None:
                sink = Gst.ElementFactory.make("gtkglsink", "wurf-gtk-video")
            if sink is None:
                print("Wurf: no hay gtksink/gtkglsink; el vídeo no se podrá incrustar")
                return
            widget = sink.get_property("widget")
            if widget is None:
                print("Wurf: el sink de vídeo no devolvió widget")
                return
            widget.set_hexpand(True)
            widget.set_vexpand(True)
            self.video_sink = sink
            self.video_widget = widget
            self.player.set_video_sink(sink)
        except Exception as exc:
            print("Wurf: vídeo embebido no disponible:", exc)

    # --------------------------------------------------------------- estructura
    def _build_ui(self):
        self.track_rows = []
        self.heart_buttons = {}
        root = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        body = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)

        sidebar = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        sidebar.get_style_context().add_class("sidebar")
        sidebar.set_size_request(222, -1)
        sidebar.set_margin_start(10)
        sidebar.set_margin_end(6)
        sidebar.set_margin_top(14)
        sidebar.set_margin_bottom(10)

        logo = RoundedImage(str(LOGO_WIDE), width=196, height=106, radius=14,
                            seed="wurf-logo", fit="contain")
        sidebar.pack_start(logo, False, False, 4)
        tagline = self._label(self.t("app_subtitle"), "dim2")
        tagline.set_margin_start(6)
        tagline.set_margin_bottom(18)
        sidebar.pack_start(tagline, False, False, 0)

        self.nav_buttons = {}
        for page, icon, key in (
            ("home", "go-home-symbolic", "nav_home"),
            ("search", "system-search-symbolic", "nav_search"),
            ("library", "folder-music-symbolic", "nav_library"),
            ("playlists", "view-list-symbolic", "nav_playlists"),
        ):
            btn = Gtk.Button()
            btn.get_style_context().add_class("nav-btn")
            btn.set_relief(Gtk.ReliefStyle.NONE)
            box = Gtk.Box(spacing=10)
            box.pack_start(Gtk.Image.new_from_icon_name(icon, Gtk.IconSize.BUTTON), False, False, 0)
            box.pack_start(self._label(self.t(key)), True, True, 0)
            btn.add(box)
            btn.connect("clicked", lambda _b, p=page: self.show_page(p))
            sidebar.pack_start(btn, False, False, 0)
            self.nav_buttons[page] = btn

        sidebar.pack_start(Gtk.Box(), True, True, 0)
        sep = Gtk.Box()
        sep.get_style_context().add_class("sidebar-sep")
        sidebar.pack_start(sep, False, False, 6)
        settings_btn = Gtk.Button()
        settings_btn.get_style_context().add_class("nav-btn")
        settings_btn.set_relief(Gtk.ReliefStyle.NONE)
        sbox = Gtk.Box(spacing=10)
        sbox.pack_start(Gtk.Image.new_from_icon_name("preferences-system-symbolic", Gtk.IconSize.BUTTON), False, False, 0)
        sbox.pack_start(self._label(self.t("nav_settings")), True, True, 0)
        settings_btn.add(sbox)
        settings_btn.connect("clicked", lambda *_: self.show_page("settings"))
        sidebar.pack_start(settings_btn, False, False, 0)
        self.nav_buttons["settings"] = settings_btn
        ver = self._label(f"Wurf {VERSION} · Linux Mint", "dim2")
        ver.set_margin_start(6)
        ver.set_margin_top(8)
        sidebar.pack_start(ver, False, False, 0)

        self.stack = Gtk.Stack()
        self.stack.get_style_context().add_class("wurf-bg")
        self.stack.set_transition_type(Gtk.StackTransitionType.CROSSFADE)
        self.stack.set_transition_duration(140)

        self.queue_revealer = Gtk.Revealer()
        self.queue_revealer.set_transition_type(Gtk.RevealerTransitionType.SLIDE_LEFT)
        self.queue_revealer.set_transition_duration(180)
        self.queue_revealer.add(self._build_queue_panel())

        body.pack_start(sidebar, False, False, 0)
        body.pack_start(self.stack, True, True, 0)
        body.pack_end(self.queue_revealer, False, False, 0)
        root.pack_start(body, True, True, 0)
        root.pack_start(self._build_player_bar(), False, False, 0)
        self.add(root)

        self._build_pages()
        if self.settings.get("first_run", True):
            self.stack.add_named(self._page_welcome(), "welcome")
            self.stack.set_visible_child_name("welcome")
            self.current_page = "welcome"
            self._set_nav_enabled(False)
        else:
            self.show_page(self.current_page)
        self.update_player_ui()

    def _build_pages(self):
        for child in list(self.stack.get_children()):
            self.stack.remove(child)
        self.stack.add_named(self._page_home(), "home")
        self.stack.add_named(self._page_search(), "search")
        self.stack.add_named(self._page_library(), "library")
        self.stack.add_named(self._page_playlists(), "playlists")
        self.stack.add_named(self._page_settings(), "settings")
        self.stack.add_named(self._page_eq(), "eq")
        self.stack.add_named(self._page_video(), "video")
        for child in self.stack.get_children():
            child.show_all()

    def _set_nav_enabled(self, enabled):
        for button in getattr(self, "nav_buttons", {}).values():
            button.set_sensitive(bool(enabled))

    # ------------------------------------------------------------- bienvenida
    def _page_welcome(self):
        outer = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        outer.get_style_context().add_class("welcome-bg")
        center = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=12)
        center.set_halign(Gtk.Align.CENTER)
        center.set_valign(Gtk.Align.CENTER)
        center.set_margin_start(30)
        center.set_margin_end(30)
        center.set_margin_top(20)
        center.set_margin_bottom(20)

        logo = RoundedImage(str(LOGO_WIDE), 400, 218, 18, "welcome-page", fit="contain")
        logo.set_halign(Gtk.Align.CENTER)
        center.pack_start(logo, False, False, 0)
        title = Gtk.Label()
        title.set_markup(
            f"<span size='xx-large' weight='bold'>{self.t('welcome_title')}</span>"
        )
        title.set_justify(Gtk.Justification.CENTER)
        title.set_line_wrap(True)
        center.pack_start(title, False, False, 0)
        sub = self._label(self.t("welcome_sub"), "dim", xalign=0.5, wrap=True)
        sub.set_max_width_chars(58)
        center.pack_start(sub, False, False, 0)

        lang_row = Gtk.Box(spacing=8)
        lang_row.set_halign(Gtk.Align.CENTER)
        lang_row.pack_start(self._label(self.t("welcome_language") + ":", "dim"), False, False, 4)
        for code, label in (("es", "Español"), ("en", "English")):
            btn = Gtk.Button(label=label)
            btn.set_relief(Gtk.ReliefStyle.NONE)
            btn.get_style_context().add_class("accent-btn" if code == self.lang else "pill")
            btn.connect("clicked", lambda _b, c=code: self.set_language(c))
            lang_row.pack_start(btn, False, False, 0)
        center.pack_start(lang_row, False, False, 6)

        actions = Gtk.Box(spacing=8)
        actions.set_halign(Gtk.Align.CENTER)
        add_folder = Gtk.Button(label=self.t("welcome_add"))
        add_folder.set_relief(Gtk.ReliefStyle.NONE)
        add_folder.get_style_context().add_class("accent-btn")
        add_folder.connect("clicked", lambda *_: self.choose_folder())
        add_files = Gtk.Button(label=self.t("add_files"))
        add_files.set_relief(Gtk.ReliefStyle.NONE)
        add_files.get_style_context().add_class("pill")
        add_files.connect("clicked", lambda *_: self.choose_files())
        start = Gtk.Button(label=self.t("welcome_start"))
        start.set_relief(Gtk.ReliefStyle.NONE)
        start.get_style_context().add_class("pill")
        start.connect("clicked", lambda *_: self._finish_welcome())
        actions.pack_start(add_folder, False, False, 0)
        actions.pack_start(add_files, False, False, 0)
        actions.pack_start(start, False, False, 0)
        center.pack_start(actions, False, False, 6)
        note = self._label(self.t("privacy_text"), "dim2", xalign=0.5, wrap=True)
        note.set_max_width_chars(58)
        center.pack_start(note, False, False, 0)
        outer.pack_start(center, True, True, 0)
        return outer

    def _finish_welcome(self):
        self.settings.set("first_run", False)
        self._set_nav_enabled(True)
        self.show_page("home")
        if self.library.all():
            self.library.scan(on_progress=self._scan_progress, on_done=self._scan_done)

    # ------------------------------------------------------------------ cola
    def _build_queue_panel(self):
        panel = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        panel.get_style_context().add_class("queue-panel")
        panel.set_size_request(320, -1)
        head = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        head.pack_start(self._label(self.t("queue"), "section"), True, True, 0)
        close = self._icon_button("window-close-symbolic", self.t("close"), self.toggle_queue)
        head.pack_end(close, False, False, 0)
        panel.pack_start(head, False, False, 0)
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        self.queue_list = Gtk.ListBox()
        self.queue_list.set_selection_mode(Gtk.SelectionMode.NONE)
        self.queue_list.set_activate_on_single_click(True)
        self.queue_list.connect("row-activated", self._on_queue_activated)
        scroll.add(self.queue_list)
        panel.pack_start(scroll, True, True, 0)
        return panel

    def toggle_queue(self):
        reveal = not self.queue_revealer.get_reveal_child()
        if reveal:
            self.refresh_queue()
        self.queue_revealer.set_reveal_child(reveal)

    def refresh_queue(self):
        if not hasattr(self, "queue_list"):
            return
        for child in list(self.queue_list.get_children()):
            self.queue_list.remove(child)
        queue = self.player.queue
        if not queue:
            self.queue_list.add(self._label(self.t("queue_empty"), "dim"))
        for index, track in enumerate(queue):
            row = self._track_row(track, queue, register=False)
            if index == self.player.index:
                row.get_style_context().add_class("current")
            self.queue_list.add(row)
        self.queue_list.show_all()

    def show_page(self, name):
        if self.settings.get("first_run", True) and name != "welcome":
            name = "welcome"
        if name == "welcome":
            self.current_page = "welcome"
            self.stack.set_visible_child_name("welcome")
            self._set_active_nav(None)
            return
        if name == "eq":
            self.current_page = "eq"
            self.stack.set_visible_child_name("eq")
            self._set_active_nav("settings")
            return
        if name == "video":
            self.current_page = "video"
            self.stack.set_visible_child_name("video")
            self._set_active_nav(None)
            return
        self.current_page = name
        self.stack.set_visible_child_name(name)
        self._set_active_nav(name)
        if name == "home":
            self.render_home()
        elif name == "library":
            self.render_library()
        elif name == "playlists":
            self.render_playlists()
        elif name == "settings":
            self.render_settings()

    def _set_active_nav(self, page):
        for key, button in self.nav_buttons.items():
            ctx = button.get_style_context()
            if key == page:
                ctx.add_class("active")
            else:
                ctx.remove_class("active")

    # -------------------------------------------------------------------- home
    def _page_home(self):
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        self.home_content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=14)
        self.home_content.set_margin_start(26)
        self.home_content.set_margin_end(26)
        self.home_content.set_margin_top(20)
        self.home_content.set_margin_bottom(26)
        scroll.add(self.home_content)
        self.render_home()
        return scroll

    def render_home(self):
        if self.home_content is None:
            return
        for child in list(self.home_content.get_children()):
            self.home_content.remove(child)
        track_count = len(self.library.all())
        hour = __import__("datetime").datetime.now().hour
        if hour < 12:
            greeting = self.t("greeting_morning")
        elif hour < 20:
            greeting = self.t("greeting_afternoon")
        else:
            greeting = self.t("greeting_evening")

        head = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        titles = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        titles.pack_start(self._label(greeting, "greeting"), False, False, 0)
        titles.pack_start(self._label(self.t("songs", n=track_count), "dim"), False, False, 0)
        head.pack_start(titles, True, True, 0)
        head.pack_end(self._icon_button("preferences-system-symbolic", self.t("settings"),
                                        lambda: self.show_page("settings")), False, False, 0)
        self.home_content.pack_start(head, False, False, 0)

        if track_count == 0:
            self.home_content.pack_start(self._empty_state(), False, False, 20)
            return

        last = self.library.by_id.get(self.settings.get("last_track"))
        if last is not None:
            self.home_content.pack_start(self._section(self.t("continue")), False, False, 4)
            self.home_content.pack_start(self._continue_card(last), False, False, 0)

        recent = self.library.recent()
        if recent:
            self.home_content.pack_start(self._section(self.t("recent")), False, False, 6)
            self.home_content.pack_start(self._card_flow(recent[:10], recent), False, False, 0)

        self.home_content.pack_start(self._section(self.t("made_for_you")), False, False, 6)
        mixes = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        mixes.pack_start(self._mix_card(self.t("shuffle_all"), self.t("shuffle_all_sub"),
                                        lambda: self.play_shuffled(self.library.all())), True, True, 0)
        mixes.pack_start(self._mix_card(self.t("favorites_mix"), self.t("favorites_mix_sub"),
                                        lambda: self.play_shuffled(self.library.favorites() or self.library.all())), True, True, 0)
        mixes.pack_start(self._mix_card(self.t("random_mix"), self.t("random_mix_sub"),
                                        lambda: self.play_shuffled(random.sample(self.library.all(), min(20, track_count)))), True, True, 0)
        self.home_content.pack_start(mixes, False, False, 0)

        head2 = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        head2.pack_start(self._section(self.t("your_library")), True, True, 0)
        see = Gtk.Button(label=self.t("see_all"))
        see.get_style_context().add_class("pill")
        see.set_relief(Gtk.ReliefStyle.NONE)
        see.connect("clicked", lambda *_: self.show_page("library"))
        head2.pack_end(see, False, False, 0)
        self.home_content.pack_start(head2, False, False, 6)

        self.home_content.pack_start(self._track_list(self.library.all()[:6], self.library.all()), False, False, 0)
        self.home_content.show_all()

    def _section(self, text):
        label = self._label(text, "section")
        label.set_margin_top(6)
        return label

    def _empty_state(self):
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=10)
        box.set_margin_top(30)
        art = RoundedImage(str(ICON), width=110, height=110, radius=26, seed="empty")
        box.pack_start(art, False, False, 0)
        box.pack_start(self._label(self.t("empty_title"), "title-lg", xalign=0.5), False, False, 0)
        sub = self._label(self.t("empty_sub"), "dim", xalign=0.5, wrap=True)
        sub.set_max_width_chars(52)
        box.pack_start(sub, False, False, 0)
        buttons = Gtk.Box(spacing=10)
        buttons.set_halign(Gtk.Align.CENTER)
        add = Gtk.Button(label=self.t("add_folder"))
        add.get_style_context().add_class("accent-btn")
        add.set_relief(Gtk.ReliefStyle.NONE)
        add.connect("clicked", lambda *_: self.choose_folder())
        files = Gtk.Button(label=self.t("add_files"))
        files.get_style_context().add_class("pill")
        files.set_relief(Gtk.ReliefStyle.NONE)
        files.connect("clicked", lambda *_: self.choose_files())
        buttons.pack_start(add, False, False, 0)
        buttons.pack_start(files, False, False, 0)
        box.pack_start(buttons, False, False, 6)
        return box

    def _continue_card(self, track: Track):
        button = Gtk.Button()
        button.get_style_context().add_class("card-btn")
        button.set_relief(Gtk.ReliefStyle.NONE)
        box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=14)
        box.pack_start(RoundedImage(track.art, 64, 64, 10, track.id), False, False, 0)
        texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        texts.pack_start(self._label(track.title, "small-title", ellipsize=True), False, False, 0)
        texts.pack_start(self._label(track.artist or self.t("unknown_artist"), "dim"), False, False, 0)
        box.pack_start(texts, True, True, 0)
        play = Gtk.Button()
        play.get_style_context().add_class("play-btn")
        play.set_relief(Gtk.ReliefStyle.NONE)
        play.set_image(Gtk.Image.new_from_icon_name("media-playback-start-symbolic", Gtk.IconSize.BUTTON))
        play.connect("clicked", lambda *_: self.play_continue(track))
        box.pack_end(play, False, False, 0)
        button.add(box)
        button.connect("clicked", lambda *_: self.play_continue(track))
        return button

    def play_continue(self, track):
        tracks = self.library.all()
        try:
            idx = next(i for i, t in enumerate(tracks) if t.id == track.id)
        except StopIteration:
            idx = 0
        pos = 0
        if self.settings.get("last_track") == track.id:
            pos = int(self.settings.get("last_position", 0))
        self.player.load(tracks, idx, play=True, position_ms=pos)

    def _card_flow(self, tracks, context):
        flow = Gtk.FlowBox()
        flow.set_selection_mode(Gtk.SelectionMode.NONE)
        flow.set_homogeneous(True)
        flow.set_max_children_per_line(6)
        flow.set_min_children_per_line(2)
        flow.set_column_spacing(8)
        flow.set_row_spacing(8)
        for track in tracks:
            flow.add(self._track_card(track, context))
        return flow

    def _track_card(self, track, context):
        button = Gtk.Button()
        button.get_style_context().add_class("card-btn")
        button.set_relief(Gtk.ReliefStyle.NONE)
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        box.pack_start(RoundedImage(track.art, 142, 142, 12, track.id), False, False, 0)
        box.pack_start(self._label(track.title, "small-title", ellipsize=True), False, False, 0)
        box.pack_start(self._label(track.artist or self.t("unknown_artist"), "dim", ellipsize=True), False, False, 0)
        button.add(box)
        button.connect("clicked", lambda *_: self.player.play_track(track, context))
        return button

    def _mix_card(self, title, subtitle, callback):
        button = Gtk.Button()
        button.get_style_context().add_class("card-btn")
        button.set_relief(Gtk.ReliefStyle.NONE)
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        circle = Gtk.Box()
        circle.set_size_request(38, 38)
        circle.set_halign(Gtk.Align.START)
        circle.set_valign(Gtk.Align.CENTER)
        icon = Gtk.Image.new_from_icon_name("media-playlist-shuffle-symbolic", Gtk.IconSize.BUTTON)
        circle.pack_start(icon, True, True, 0)
        circle.get_style_context().add_class("mix-icon")
        box.pack_start(circle, False, False, 0)
        box.pack_start(self._label(title, "small-title"), False, False, 0)
        box.pack_start(self._label(subtitle, "dim", wrap=True), False, False, 0)
        button.add(box)
        button.connect("clicked", lambda *_: callback())
        return button

    def play_shuffled(self, tracks):
        if not tracks:
            return
        shuffled = list(tracks)
        random.shuffle(shuffled)
        self.player.set_shuffle(False)
        self.player.set_repeat(0)
        self.player.load(shuffled, 0, play=True)
        self.player.set_shuffle(True)

    # --------------------------------------------------------------- biblioteca
    def _page_library(self):
        outer = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        head = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        head.set_margin_start(26)
        head.set_margin_end(26)
        head.set_margin_top(20)
        head.set_margin_bottom(6)
        head.pack_start(self._label(self.t("your_library"), "page-title"), True, True, 0)
        add = Gtk.MenuButton()
        add.set_image(Gtk.Image.new_from_icon_name("list-add-symbolic", Gtk.IconSize.BUTTON))
        add.get_style_context().add_class("pill")
        add.set_tooltip_text(self.t("add_music"))
        menu = Gtk.Menu()
        item_folder = Gtk.MenuItem(label=self.t("add_folder"))
        item_folder.connect("activate", lambda *_: self.choose_folder())
        item_files = Gtk.MenuItem(label=self.t("add_files"))
        item_files.connect("activate", lambda *_: self.choose_files())
        item_scan = Gtk.MenuItem(label=self.t("rescan"))
        item_scan.connect("activate", lambda *_: self.scan_library())
        menu.append(item_folder)
        menu.append(item_files)
        menu.append(item_scan)
        menu.show_all()
        add.set_popup(menu)
        head.pack_end(add, False, False, 0)
        outer.pack_start(head, False, False, 0)

        chips = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        chips.set_margin_start(26)
        chips.set_margin_end(26)
        chips.set_margin_bottom(8)
        for key, text in (
            ("songs", "songs_tab"), ("albums", "albums"), ("artists", "artists"), ("favorites", "favorites"),
        ):
            btn = Gtk.Button(label=self.t(text))
            btn.get_style_context().add_class("chip")
            btn.set_relief(Gtk.ReliefStyle.NONE)
            btn.connect("clicked", lambda _b, k=key: self.set_filter(k))
            chips.pack_start(btn, False, False, 0)
            self.lib_chips[key] = btn
        outer.pack_start(chips, False, False, 0)

        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        self.library_content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        self.library_content.set_margin_start(20)
        self.library_content.set_margin_end(20)
        self.library_content.set_margin_bottom(20)
        scroll.add(self.library_content)
        outer.pack_start(scroll, True, True, 0)
        self.render_library()
        return outer

    def set_filter(self, key):
        self.library_filter = key
        self.render_library()

    def render_library(self):
        if self.library_content is None:
            return
        for child in list(self.library_content.get_children()):
            self.library_content.remove(child)
        for key, btn in self.lib_chips.items():
            ctx = btn.get_style_context()
            if key == self.library_filter:
                ctx.add_class("active")
            else:
                ctx.remove_class("active")
        tracks = self.library.all()
        if not tracks:
            self.library_content.pack_start(self._empty_state(), False, False, 20)
            self.library_content.show_all()
            return
        if self.library_filter == "songs":
            self.library_content.pack_start(self._list_toolbar(len(tracks), tracks), False, False, 0)
            self.library_content.pack_start(self._track_list(tracks, tracks), False, False, 0)
        elif self.library_filter == "albums":
            flow = Gtk.FlowBox()
            flow.set_selection_mode(Gtk.SelectionMode.NONE)
            flow.set_homogeneous(True)
            flow.set_max_children_per_line(4)
            flow.set_column_spacing(12)
            flow.set_row_spacing(12)
            for album in self.library.albums():
                flow.add(self._album_card(album))
            self.library_content.pack_start(flow, False, False, 6)
        elif self.library_filter == "artists":
            for artist in self.library.artists():
                self.library_content.pack_start(self._artist_row(artist), False, False, 0)
        else:
            favs = self.library.favorites()
            if not favs:
                msg = self._label(self.t("favorites_empty"), "dim", wrap=True)
                msg.set_margin_top(20)
                self.library_content.pack_start(msg, False, False, 0)
            else:
                self.library_content.pack_start(self._list_toolbar(len(favs), favs), False, False, 0)
                self.library_content.pack_start(self._track_list(favs, favs), False, False, 0)
        self.library_content.show_all()

    def _list_toolbar(self, count, tracks):
        row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=10)
        row.set_margin_start(6)
        row.set_margin_end(6)
        row.set_margin_top(4)
        row.pack_start(self._label(self.t("songs", n=count), "dim"), True, True, 0)
        play = Gtk.Button(label=self.t("play_all"))
        play.get_style_context().add_class("pill")
        play.set_relief(Gtk.ReliefStyle.NONE)
        play.connect("clicked", lambda *_: self.player.play_track(tracks[0], tracks))
        shuffle = Gtk.Button(label=self.t("shuffle"))
        shuffle.get_style_context().add_class("pill")
        shuffle.set_relief(Gtk.ReliefStyle.NONE)
        shuffle.connect("clicked", lambda *_: self.play_shuffled(tracks))
        row.pack_end(shuffle, False, False, 0)
        row.pack_end(play, False, False, 0)
        return row

    def _track_list(self, tracks, context, playlist_id=None):
        listbox = Gtk.ListBox()
        listbox.set_selection_mode(Gtk.SelectionMode.NONE)
        listbox.set_activate_on_single_click(True)
        listbox.connect("row-activated", self._on_row_activated)
        for track in tracks:
            listbox.add(self._track_row(track, context, playlist_id=playlist_id))
        return listbox

    def _track_row(self, track, context, register=True, playlist_id=None):
        row = Gtk.ListBoxRow()
        row.track = track
        row.context = context
        row.set_activatable(True)
        box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        box.set_margin_start(8)
        box.set_margin_end(8)
        box.set_margin_top(7)
        box.set_margin_bottom(7)
        art = RoundedImage(track.art, 46, 46, 7, track.id)
        box.pack_start(art, False, False, 0)
        texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=1)
        title = self._label(track.title, "track-title", ellipsize=True)
        sub = self._label(
            (track.artist or self.t("unknown_artist")) + ((" · " + track.album) if track.album else ""),
            "track-sub", ellipsize=True,
        )
        texts.pack_start(title, False, False, 0)
        texts.pack_start(sub, False, False, 0)
        box.pack_start(texts, True, True, 0)
        box.pack_start(self._label(fmt_time(track.duration), "dim"), False, False, 0)
        heart = Gtk.Button()
        favorite = track.id in set(self.settings.get("favorites", []))
        heart.set_relief(Gtk.ReliefStyle.NONE)
        heart.get_style_context().add_class("icon-btn")
        heart.set_label("♥" if favorite else "♡")
        heart.get_style_context().add_class("fav-on" if favorite else "fav-off")
        heart.set_tooltip_text(self.t("favorites"))
        heart.connect("clicked", lambda *_: self.toggle_favorite(track))
        box.pack_start(heart, False, False, 0)
        if register:
            self.heart_buttons[track.id] = heart
        menu = Gtk.MenuButton()
        menu.set_image(Gtk.Image.new_from_icon_name("view-more-symbolic", Gtk.IconSize.BUTTON))
        menu.get_style_context().add_class("icon-btn")
        popup = Gtk.Menu()
        item_next = Gtk.MenuItem(label=self.t("play"))
        item_next.connect("activate", lambda *_: self.play_next(track))
        item_queue = Gtk.MenuItem(label=self.t("queue"))
        item_queue.connect("activate", lambda *_: self.add_queue(track))
        item_fav = Gtk.MenuItem(label=self.t("favorites"))
        item_fav.connect("activate", lambda *_: self.toggle_favorite(track))
        item_add = Gtk.MenuItem(label=self.t("playlist_add"))
        item_add.connect("activate", lambda *_: self.show_add_to_playlist(track))
        item_remove = Gtk.MenuItem(label=self.t("remove_library"))
        item_remove.connect("activate", lambda *_: self.remove_track(track))
        popup.append(item_next)
        popup.append(item_queue)
        popup.append(item_add)
        popup.append(item_fav)
        popup.append(item_remove)
        if playlist_id:
            item_remove_playlist = Gtk.MenuItem(label=self.t("playlist_remove_song"))
            item_remove_playlist.connect(
                "activate", lambda *_: self._remove_from_playlist(playlist_id, track)
            )
            popup.append(item_remove_playlist)
        popup.show_all()
        menu.set_popup(popup)
        box.pack_start(menu, False, False, 0)
        row.add(box)
        if register:
            self.track_rows.append((track.id, row))
        if self.player.current and self.player.current.id == track.id:
            row.get_style_context().add_class("current")
        return row

    def _on_row_activated(self, _listbox, row):
        track = getattr(row, "track", None)
        context = getattr(row, "context", None) or self.library.all()
        if track:
            self.player.play_track(track, context)

    def _album_card(self, album):
        button = Gtk.Button()
        button.get_style_context().add_class("card-btn")
        button.set_relief(Gtk.ReliefStyle.NONE)
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        box.pack_start(RoundedImage(album["art"], 150, 150, 12, album["album"] or album["artist"]), False, False, 0)
        box.pack_start(self._label(album["album"] or self.t("unknown_album"), "small-title", ellipsize=True), False, False, 0)
        box.pack_start(self._label(album["artist"] or self.t("unknown_artist"), "dim", ellipsize=True), False, False, 0)
        box.pack_start(self._label(self.t("songs", n=len(album["tracks"])), "dim2"), False, False, 0)
        button.add(box)
        button.connect("clicked", lambda *_: self.show_album(album))
        return button

    def _artist_row(self, artist):
        button = Gtk.Button()
        button.get_style_context().add_class("card-btn")
        button.set_relief(Gtk.ReliefStyle.NONE)
        box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        box.pack_start(RoundedImage(artist["art"], 52, 52, 26, artist["artist"]), False, False, 0)
        texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        texts.pack_start(self._label(artist["artist"] or self.t("unknown_artist"), "small-title"), False, False, 0)
        texts.pack_start(self._label(self.t("songs", n=len(artist["tracks"])), "dim"), False, False, 0)
        box.pack_start(texts, True, True, 0)
        button.add(box)
        button.connect("clicked", lambda *_: self.show_artist(artist))
        return button

    def _show_group(self, title, subtitle, art_path, tracks, seed,
                    return_page="library", playlist_id=None):
        page = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        head = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=10)
        head.set_margin_start(20)
        head.set_margin_end(20)
        head.set_margin_top(16)
        back = self._icon_button(
            "go-previous-symbolic", self.t("back"),
            lambda: self.close_detail(page, return_page=return_page),
        )
        head.pack_start(back, False, False, 0)
        head.pack_start(RoundedImage(art_path, 72, 72, 12, seed), False, False, 0)
        texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        texts.pack_start(self._label(title, "title-lg", ellipsize=True), False, False, 0)
        texts.pack_start(self._label(subtitle, "dim"), False, False, 0)
        head.pack_start(texts, True, True, 0)
        if tracks:
            shuffle = Gtk.Button()
            shuffle.get_style_context().add_class("icon-btn")
            shuffle.set_relief(Gtk.ReliefStyle.NONE)
            shuffle.set_image(Gtk.Image.new_from_icon_name(
                "media-playlist-shuffle-symbolic", Gtk.IconSize.BUTTON
            ))
            shuffle.set_tooltip_text(self.t("playlist_play_shuffled"))
            shuffle.connect("clicked", lambda *_: self.play_shuffled(tracks))
            head.pack_end(shuffle, False, False, 0)
            play = Gtk.Button(label=self.t("play_all"))
            play.get_style_context().add_class("accent-btn")
            play.set_relief(Gtk.ReliefStyle.NONE)
            play.connect("clicked", lambda *_: self.player.play_track(tracks[0], tracks))
            head.pack_end(play, False, False, 0)
        page.pack_start(head, False, False, 0)
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        content.set_margin_start(12)
        content.set_margin_end(12)
        if tracks:
            content.pack_start(self._track_list(tracks, tracks, playlist_id=playlist_id), False, False, 0)
        else:
            empty = self._label(self.t("playlist_no_tracks"), "dim", wrap=True)
            empty.set_margin_start(12)
            empty.set_margin_top(16)
            content.pack_start(empty, False, False, 0)
        scroll.add(content)
        page.pack_start(scroll, True, True, 0)
        page.show_all()
        old = self.stack.get_child_by_name("detail")
        if old is not None:
            self.stack.remove(old)
        self.stack.add_named(page, "detail")
        self.stack.set_visible_child_name("detail")
        self._current_detail_page = page
        self._detail_return_page = return_page
        return page

    def show_album(self, album):
        self._show_group(
            album["album"] or self.t("unknown_album"),
            album["artist"] or self.t("unknown_artist"),
            album["art"], album["tracks"], album["album"] or "album",
        )

    def show_artist(self, artist):
        self._show_group(
            artist["artist"] or self.t("unknown_artist"),
            self.t("songs", n=len(artist["tracks"])),
            artist["art"], artist["tracks"], artist["artist"] or "artist",
        )

    def close_detail(self, page, return_page=None):
        target = return_page or getattr(self, "_detail_return_page", "library") or "library"
        if target in ("detail", "video", "eq", "welcome"):
            target = "library"
        self.stack.set_visible_child_name(target)
        self.stack.remove(page)
        self.current_page = target
        self._set_active_nav(target)
        if target == "playlists":
            self.render_playlists()

    def toggle_favorite(self, track):
        favorites = list(self.settings.get("favorites", []))
        if track.id in favorites:
            favorites.remove(track.id)
        else:
            favorites.append(track.id)
        self.settings.set("favorites", favorites)
        self._refresh_hearts()
        if self.current_page == "library" and self.library_filter == "favorites":
            self.render_library()

    def _refresh_hearts(self):
        favorites = set(self.settings.get("favorites", []))
        for tid, button in list(self.heart_buttons.items()):
            if not button.get_parent():
                continue
            favorite = tid in favorites
            button.set_label("♥" if favorite else "♡")
            ctx = button.get_style_context()
            if favorite:
                ctx.add_class("fav-on")
                ctx.remove_class("fav-off")
            else:
                ctx.add_class("fav-off")
                ctx.remove_class("fav-on")

    def remove_track(self, track):
        self.library.hide(track)
        self.render_home()
        self.render_library()
        if self.current_page == "home":
            self.render_home()

    def play_next(self, track):
        self.player.add_next(track)

    def add_queue(self, track):
        self.player.add_to_queue(track)

    # ---------------------------------------------------------------- búsqueda
    def _page_search(self):
        outer = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        head = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        head.set_margin_start(26)
        head.set_margin_end(26)
        head.set_margin_top(20)
        head.pack_start(self._label(self.t("nav_search"), "page-title"), False, False, 0)
        entry = Gtk.SearchEntry()
        entry.set_placeholder_text(self.t("search_placeholder"))
        entry.connect("search-changed", lambda *_: self.render_search(entry.get_text()))
        head.pack_start(entry, False, False, 0)
        self.search_entry = entry
        outer.pack_start(head, False, False, 0)
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        self.search_results = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        self.search_results.set_margin_start(20)
        self.search_results.set_margin_end(20)
        self.search_results.set_margin_top(10)
        self.search_results.set_margin_bottom(20)
        scroll.add(self.search_results)
        outer.pack_start(scroll, True, True, 0)
        self.render_search("")
        return outer

    def render_search(self, query):
        if self.search_results is None:
            return
        for child in list(self.search_results.get_children()):
            self.search_results.remove(child)
        query = (query or "").strip()
        if not query:
            self.search_results.pack_start(self._label(self.t("search_title"), "section"), False, False, 0)
            self.search_results.pack_start(self._label(self.t("search_sub"), "dim", wrap=True), False, False, 0)
            card = Gtk.Button()
            card.get_style_context().add_class("card-btn")
            card.set_relief(Gtk.ReliefStyle.NONE)
            inner = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
            inner.pack_start(RoundedImage(str(ICON), 68, 68, 14, "search"), False, False, 0)
            texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
            texts.pack_start(self._label(self.t("shuffle_all"), "small-title"), False, False, 0)
            texts.pack_start(self._label(self.t("shuffle_all_sub"), "dim"), False, False, 0)
            inner.pack_start(texts, True, True, 0)
            card.add(inner)
            card.connect("clicked", lambda *_: self.play_shuffled(self.library.all()))
            self.search_results.pack_start(card, False, False, 8)
            self.search_results.show_all()
            return
        q = query.lower()
        results = [
            t for t in self.library.all()
            if q in t.title.lower() or q in t.artist.lower() or q in t.album.lower()
        ]
        if not results:
            self.search_results.pack_start(self._label(self.t("no_results", q=query), "dim"), False, False, 0)
        else:
            self.search_results.pack_start(self._label(self.t("songs", n=len(results)), "dim"), False, False, 0)
            self.search_results.pack_start(self._track_list(results, results), False, False, 0)
        self.search_results.show_all()

    # ---------------------------------------------------------------- listas
    def _page_playlists(self):
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=10)
        content.set_margin_start(20)
        content.set_margin_end(20)
        content.set_margin_top(18)
        content.set_margin_bottom(24)
        head = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=10)
        head.pack_start(self._label(self.t("playlists_title"), "page-title"), True, True, 0)
        new_btn = Gtk.Button(label=self.t("playlist_new"))
        new_btn.get_style_context().add_class("accent-btn")
        new_btn.set_relief(Gtk.ReliefStyle.NONE)
        new_btn.connect("clicked", lambda *_: self.create_playlist_dialog())
        head.pack_end(new_btn, False, False, 0)
        content.pack_start(head, False, False, 0)
        content.pack_start(self._label(self.t("playlists_sub"), "dim"), False, False, 6)
        self.playlists_content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        content.pack_start(self.playlists_content, False, False, 0)
        scroll.add(content)
        self.render_playlists()
        return scroll

    def render_playlists(self):
        if self.playlists_content is None:
            return
        for child in list(self.playlists_content.get_children()):
            self.playlists_content.remove(child)
        playlists = self.library.playlists()
        if not playlists:
            empty = self._label(self.t("playlist_empty"), "dim", wrap=True)
            empty.set_margin_top(14)
            self.playlists_content.pack_start(empty, False, False, 0)
        else:
            for playlist in playlists:
                self.playlists_content.pack_start(self._playlist_row(playlist), False, False, 0)
        self.playlists_content.show_all()

    def _playlist_row(self, playlist):
        button = Gtk.Button()
        button.get_style_context().add_class("card-btn")
        button.set_relief(Gtk.ReliefStyle.NONE)
        box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        tracks = self.library.playlist_tracks(playlist["id"])
        art = next((t.art for t in tracks if t.art), None)
        box.pack_start(RoundedImage(art, 52, 52, 10, "playlist-" + playlist["id"]), False, False, 0)
        texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        texts.pack_start(self._label(playlist["name"], "small-title", ellipsize=True), False, False, 0)
        texts.pack_start(self._label(self.t("playlist_songs", n=len(tracks)), "dim"), False, False, 0)
        box.pack_start(texts, True, True, 0)
        if tracks:
            shuffle_btn = self._icon_button(
                "media-playlist-shuffle-symbolic",
                self.t("playlist_play_shuffled"),
                lambda t=list(tracks): self.play_shuffled(t),
            )
            box.pack_end(shuffle_btn, False, False, 0)
        menu = Gtk.MenuButton()
        menu.set_image(Gtk.Image.new_from_icon_name("view-more-symbolic", Gtk.IconSize.BUTTON))
        menu.get_style_context().add_class("icon-btn")
        popup = Gtk.Menu()
        item_rename = Gtk.MenuItem(label=self.t("playlist_rename"))
        item_rename.connect("activate", lambda *_: self.rename_playlist_dialog(playlist))
        item_delete = Gtk.MenuItem(label=self.t("playlist_delete"))
        item_delete.connect("activate", lambda *_: self.delete_playlist_dialog(playlist))
        popup.append(item_rename)
        popup.append(item_delete)
        popup.show_all()
        menu.set_popup(popup)
        box.pack_end(menu, False, False, 0)
        button.add(box)
        button.connect("clicked", lambda *_: self.open_playlist(playlist["id"]))
        return button

    def _ask_playlist_name(self, title, initial=""):
        dialog = Gtk.Dialog(title=title, transient_for=self, modal=True)
        dialog.add_buttons(self.t("cancel"), Gtk.ResponseType.CANCEL,
                           self.t("playlist_create"), Gtk.ResponseType.OK)
        entry = Gtk.Entry()
        entry.set_text(initial)
        entry.set_activates_default(True)
        entry.set_placeholder_text(self.t("playlist_name"))
        entry.set_margin_start(18)
        entry.set_margin_end(18)
        entry.set_margin_top(12)
        entry.set_margin_bottom(12)
        dialog.get_content_area().add(entry)
        dialog.set_default_response(Gtk.ResponseType.OK)
        dialog.show_all()
        response = dialog.run()
        name = entry.get_text().strip()
        dialog.destroy()
        if response != Gtk.ResponseType.OK:
            return None
        if not name:
            self._message(self.t("playlist_name_empty"))
            return None
        return name

    def _message(self, text):
        dialog = Gtk.MessageDialog(
            transient_for=self, modal=True, message_type=Gtk.MessageType.INFO,
            buttons=Gtk.ButtonsType.OK, text=text,
        )
        dialog.run()
        dialog.destroy()

    def create_playlist_dialog(self):
        name = self._ask_playlist_name(self.t("playlist_new"))
        if not name:
            return
        if any(p["name"].lower() == name.lower() for p in self.library.playlists()):
            self._message(self.t("playlist_exists"))
            return
        self.library.create_playlist(name)
        self.render_playlists()

    def rename_playlist_dialog(self, playlist):
        name = self._ask_playlist_name(self.t("playlist_rename_title"), playlist["name"])
        if not name:
            return
        if any(p["id"] != playlist["id"] and p["name"].lower() == name.lower()
               for p in self.library.playlists()):
            self._message(self.t("playlist_exists"))
            return
        self.library.rename_playlist(playlist["id"], name)
        self.render_playlists()

    def delete_playlist_dialog(self, playlist):
        dialog = Gtk.MessageDialog(
            transient_for=self, modal=True, message_type=Gtk.MessageType.QUESTION,
            buttons=Gtk.ButtonsType.OK_CANCEL,
            text=self.t("playlist_delete_confirm", name=playlist["name"]),
        )
        response = dialog.run()
        dialog.destroy()
        if response == Gtk.ResponseType.OK:
            self.library.delete_playlist(playlist["id"])
            self.render_playlists()

    def open_playlist(self, playlist_id):
        playlist = self.library.playlist_by_id(playlist_id)
        if playlist is None:
            return
        tracks = self.library.playlist_tracks(playlist_id)
        page = self._show_group(
            playlist["name"],
            self.t("playlist_songs", n=len(tracks)),
            tracks[0].art if tracks else None,
            tracks,
            "playlist-" + playlist_id,
            return_page="playlists",
            playlist_id=playlist_id,
        )
        if not tracks and page is not None:
            # _show_group already renders an empty message; keep the page usable.
            pass

    def show_add_to_playlist(self, track):
        playlists = self.library.playlists()
        dialog = Gtk.Dialog(title=self.t("playlist_add_title"), transient_for=self, modal=True)
        dialog.add_buttons(self.t("cancel"), Gtk.ResponseType.CANCEL,
                           self.t("playlist_add"), Gtk.ResponseType.OK)
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        box.set_margin_start(18)
        box.set_margin_end(18)
        box.set_margin_top(12)
        box.set_margin_bottom(12)
        box.pack_start(self._label(track.title, "small-title", ellipsize=True), False, False, 0)
        combo = Gtk.ComboBoxText()
        if playlists:
            box.pack_start(self._label(self.t("playlist_choose"), "dim"), False, False, 0)
            for playlist in playlists:
                combo.append(playlist["id"], playlist["name"])
            combo.set_active(0)
            box.pack_start(combo, False, False, 0)
        box.pack_start(self._label(self.t("playlist_or_new"), "dim"), False, False, 4)
        entry = Gtk.Entry()
        entry.set_placeholder_text(self.t("playlist_name"))
        box.pack_start(entry, False, False, 0)
        dialog.get_content_area().add(box)
        dialog.show_all()
        response = dialog.run()
        new_name = entry.get_text().strip()
        playlist_id = combo.get_active_id() if playlists else None
        dialog.destroy()
        if response != Gtk.ResponseType.OK:
            return
        if new_name:
            if any(p["name"].lower() == new_name.lower() for p in playlists):
                self._message(self.t("playlist_exists"))
                return
            playlist = self.library.create_playlist(new_name)
            if playlist:
                self.library.add_to_playlist(playlist["id"], track)
                self.render_playlists()
            return
        if playlist_id:
            self.library.add_to_playlist(playlist_id, track)
            self.render_playlists()
        else:
            self._message(self.t("playlist_name_empty"))

    def _remove_from_playlist(self, playlist_id, track):
        self.library.remove_from_playlist(playlist_id, track.id)
        page = getattr(self, "_current_detail_page", None)
        if page is not None:
            self.close_detail(page, return_page="playlists")
        self.open_playlist(playlist_id)

    # ---------------------------------------------------------------- ajustes
    def _page_video(self):
        page = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        page.get_style_context().add_class("video-page")
        head = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=10)
        head.set_margin_start(18)
        head.set_margin_end(18)
        head.set_margin_top(14)
        head.set_margin_bottom(10)
        head.pack_start(
            self._icon_button("go-previous-symbolic", self.t("back"), self._video_go_back),
            False, False, 0,
        )
        self.video_title = self._label("", "title-lg", ellipsize=True)
        head.pack_start(self.video_title, True, True, 0)
        page.pack_start(head, False, False, 0)

        stage = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        stage.get_style_context().add_class("video-stage")
        stage.set_hexpand(True)
        stage.set_vexpand(True)
        if self.video_widget is not None:
            parent = self.video_widget.get_parent()
            if parent is not None:
                parent.remove(self.video_widget)
            self.video_widget.set_halign(Gtk.Align.FILL)
            self.video_widget.set_valign(Gtk.Align.FILL)
            stage.pack_start(self.video_widget, True, True, 0)
        else:
            msg = self._label(
                "El vídeo incrustado no está disponible en este equipo. "
                "Instala gstreamer1.0-gtk3 para ver MP4 dentro de Wurf.",
                "dim", xalign=0.5, wrap=True,
            )
            msg.set_valign(Gtk.Align.CENTER)
            msg.set_halign(Gtk.Align.CENTER)
            stage.pack_start(msg, True, True, 0)
        page.pack_start(stage, True, True, 0)
        self.video_page = page
        return page

    def _video_go_back(self):
        target = self._video_return_page
        if target in ("video", "welcome", "eq", "detail"):
            target = "home"
        self.show_page(target)

    def _sync_video_page(self):
        track = self.player.current
        is_video = bool(track and getattr(track, "has_video", False))
        if is_video and self.video_widget is not None:
            if self.current_page != "video":
                if self.current_page not in ("video", "welcome", "eq", "detail"):
                    self._video_return_page = self.current_page
                self.show_page("video")
            if self.video_title is not None and track is not None:
                self.video_title.set_text(track.title)
        elif self.current_page == "video":
            self._video_go_back()

    def _page_settings(self):
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        self.settings_content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        self.settings_content.set_margin_start(26)
        self.settings_content.set_margin_end(26)
        self.settings_content.set_margin_top(20)
        self.settings_content.set_margin_bottom(24)
        scroll.add(self.settings_content)
        self.render_settings()
        return scroll

    def _settings_section(self, title):
        label = self._label(title.upper(), "dim")
        label.set_margin_top(16)
        label.set_margin_bottom(4)
        label.set_margin_start(4)
        return label

    def _settings_row(self, title, subtitle=None, control=None):
        row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        row.get_style_context().add_class("settings-row")
        texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        texts.pack_start(self._label(title, "small-title"), False, False, 0)
        if subtitle:
            texts.pack_start(self._label(subtitle, "dim", wrap=True), False, False, 0)
        row.pack_start(texts, True, True, 0)
        if control is not None:
            row.pack_end(control, False, False, 0)
        return row

    def render_settings(self):
        if not hasattr(self, "settings_content") or self.settings_content is None:
            return
        self._bg_dim_label = None
        content = self.settings_content
        for child in list(content.get_children()):
            content.remove(child)
        content.pack_start(self._label(self.t("settings"), "page-title"), False, False, 0)

        content.pack_start(self._settings_section(self.t("appearance")), False, False, 0)
        card = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        card.get_style_context().add_class("settings-card")
        lang_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        for code, name in (("es", "Español"), ("en", "English")):
            btn = Gtk.Button(label=name)
            btn.set_relief(Gtk.ReliefStyle.NONE)
            btn.get_style_context().add_class("pill")
            if self.lang == code:
                btn.get_style_context().add_class("accent-btn")
            btn.connect("clicked", lambda _b, c=code: self.set_language(c))
            lang_box.pack_start(btn, False, False, 0)
        card.pack_start(self._settings_row(self.t("language"), None, lang_box), False, False, 0)
        accent_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=4)
        current_accent = self.settings.get("accent", "green")
        for key, colors in ACCENTS.items():
            swatch_btn = Gtk.Button()
            swatch_btn.set_relief(Gtk.ReliefStyle.NONE)
            swatch_btn.get_style_context().add_class("swatch-btn")
            if key == current_accent:
                swatch_btn.get_style_context().add_class("selected")
            swatch_btn.add(ColorSwatch(colors[0]))
            swatch_btn.set_tooltip_text(key)
            swatch_btn.connect("clicked", lambda _b, a=key: self.set_accent(a))
            accent_box.pack_start(swatch_btn, False, False, 0)
        card.pack_start(self._settings_row(self.t("accent_color"), None, accent_box), False, False, 0)
        eq_btn = Gtk.Button(label=self.t("equalizer"))
        eq_btn.get_style_context().add_class("pill")
        eq_btn.set_relief(Gtk.ReliefStyle.NONE)
        eq_btn.connect("clicked", lambda *_: self.show_page("eq"))
        card.pack_start(self._settings_row(self.t("equalizer"), self.t("eq_enable_sub"), eq_btn), False, False, 0)
        content.pack_start(card, False, False, 0)

        content.pack_start(self._settings_section(self.t("wallpaper")), False, False, 0)
        wcard = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        wcard.get_style_context().add_class("settings-card")
        bg = self.settings.get("background")
        has_bg = bool(bg and Path(bg).exists())
        wrow = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        wrow.get_style_context().add_class("settings-row")
        if has_bg:
            preview = RoundedImage(bg, 64, 40, 8, "bg-preview", fit="cover")
        else:
            preview = Gtk.Image.new_from_icon_name("image-x-generic-symbolic", Gtk.IconSize.DND)
            preview.set_size_request(64, 40)
        wrow.pack_start(preview, False, False, 0)
        texts = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        texts.pack_start(self._label(self.t("wallpaper_title"), "small-title"), False, False, 0)
        texts.pack_start(self._label(
            self.t("wallpaper_sub") if has_bg else self.t("wallpaper_none"), "dim"
        ), False, False, 0)
        wrow.pack_start(texts, True, True, 0)
        buttons = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        choose_bg = Gtk.Button(label=self.t("change_image") if has_bg else self.t("choose_image"))
        choose_bg.get_style_context().add_class("pill")
        choose_bg.set_relief(Gtk.ReliefStyle.NONE)
        choose_bg.connect("clicked", lambda *_: self.choose_background())
        buttons.pack_start(choose_bg, False, False, 0)
        if has_bg:
            remove_bg = Gtk.Button(label=self.t("remove"))
            remove_bg.get_style_context().add_class("pill")
            remove_bg.set_relief(Gtk.ReliefStyle.NONE)
            remove_bg.connect("clicked", lambda *_: self.remove_background())
            buttons.pack_start(remove_bg, False, False, 0)
        wrow.pack_end(buttons, False, False, 0)
        wcard.pack_start(wrow, False, False, 0)
        if has_bg:
            dim_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
            dim_box.set_valign(Gtk.Align.CENTER)
            dim_scale = Gtk.Scale.new_with_range(Gtk.Orientation.HORIZONTAL, 0, 85, 1)
            dim_scale.set_value(int(self.settings.get("background_dim", 55)))
            dim_scale.set_draw_value(False)
            dim_scale.set_size_request(180, -1)
            dim_scale.connect("value-changed", self._on_bg_dim)
            self._bg_dim_label = self._label(
                f"{int(self.settings.get('background_dim', 55))}%", "dim"
            )
            dim_box.pack_start(dim_scale, False, False, 0)
            dim_box.pack_start(self._bg_dim_label, False, False, 0)
            wcard.pack_start(self._settings_row(self.t("background_dim"), None, dim_box), False, False, 0)
        content.pack_start(wcard, False, False, 0)

        content.pack_start(self._settings_section(self.t("library")), False, False, 0)
        card = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        card.get_style_context().add_class("settings-card")
        folders = self.settings.get("folders", [])
        if not folders:
            card.pack_start(self._settings_row(self.t("no_folders")), False, False, 0)
        for folder in folders:
            row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
            row.get_style_context().add_class("settings-row")
            row.pack_start(self._label(folder, "dim", ellipsize=True), True, True, 0)
            remove = self._icon_button("user-trash-symbolic", self.t("remove"),
                                       lambda f=folder: self.remove_folder(f))
            open_btn = self._icon_button("folder-open-symbolic", self.t("open_folder"),
                                         lambda f=folder: self.open_folder(f))
            row.pack_end(remove, False, False, 0)
            row.pack_end(open_btn, False, False, 0)
            card.pack_start(row, False, False, 0)
        files = self.settings.get("files", [])
        if files:
            card.pack_start(self._settings_row(self.t("manual_files", n=len(files))), False, False, 0)
        add_folder = Gtk.Button(label=self.t("add_folder"))
        add_folder.get_style_context().add_class("pill")
        add_folder.set_relief(Gtk.ReliefStyle.NONE)
        add_folder.connect("clicked", lambda *_: self.choose_folder())
        add_files = Gtk.Button(label=self.t("add_files"))
        add_files.get_style_context().add_class("pill")
        add_files.set_relief(Gtk.ReliefStyle.NONE)
        add_files.connect("clicked", lambda *_: self.choose_files())
        scan = Gtk.Button(label=self.t("rescan"))
        scan.get_style_context().add_class("pill")
        scan.set_relief(Gtk.ReliefStyle.NONE)
        scan.connect("clicked", lambda *_: self.scan_library())
        controls = Gtk.Box(spacing=6)
        controls.pack_start(add_folder, False, False, 0)
        controls.pack_start(add_files, False, False, 0)
        controls.pack_start(scan, False, False, 0)
        card.pack_start(self._settings_row(self.t("settings_library"), None, controls), False, False, 0)
        self.scan_label = self._label("", "dim")
        card.pack_start(self._settings_row(self.t("library_count", n=len(self.library.all())),
                                           None, self.scan_label), False, False, 0)
        content.pack_start(card, False, False, 0)

        content.pack_start(self._settings_section(self.t("about")), False, False, 0)
        card = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        card.get_style_context().add_class("settings-card")
        card.pack_start(self._settings_row("Wurf", f"{self.t('version')} {VERSION}"), False, False, 0)
        card.pack_start(self._settings_row(self.t("privacy"), self.t("privacy_text")), False, False, 0)
        logo = RoundedImage(str(LOGO_WIDE), 250, 136, 14, "about", fit="contain")
        wrapper = Gtk.Box()
        wrapper.get_style_context().add_class("settings-row")
        wrapper.pack_start(logo, False, False, 0)
        card.pack_start(wrapper, False, False, 0)
        content.pack_start(card, False, False, 0)

        content.pack_start(self._settings_section(self.t("credits")), False, False, 0)
        credits = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        credits.get_style_context().add_class("settings-card")
        credits.pack_start(
            self._settings_row(self.t("creator"), "Gerardo Ernesto Morataya Bernabe"),
            False, False, 0,
        )
        credits.pack_start(
            self._settings_row(self.t("marketing"), "Polaya"),
            False, False, 0,
        )
        content.pack_start(credits, False, False, 0)
        content.show_all()

    def set_language(self, code):
        if code == self.lang:
            return
        self.settings.set("language", code)
        self.lang = code
        old = self.get_child()
        if old is not None:
            self.remove(old)
        self.current_page = "home"
        self.library_filter = "songs"
        self._build_ui()
        self.show_all()
        self.update_player_ui()

    # --------------------------------------------------------------- apariencia
    def _apply_css(self):
        bg = self.settings.get("background")
        path = None
        if bg and Path(bg).exists() and self._bg_cache.exists():
            path = self._bg_cache
        self._has_bg = path is not None
        self.css_provider.load_from_data(build_css(
            self.settings.get("accent", "green"), path
        ))

    def _refresh_background(self):
        bg = self.settings.get("background")
        if bg and Path(bg).exists():
            try:
                new_cache = CACHE_DIR / f"background_{int(time.time() * 1000)}.png"
                render_background(bg, new_cache,
                                  int(self.settings.get("background_dim", 55)))
                old_cache = self._bg_cache
                self._bg_cache = new_cache
                if old_cache and old_cache != new_cache:
                    try:
                        old_cache.unlink()
                    except OSError:
                        pass
            except Exception:
                pass
        self._apply_css()

    def set_accent(self, accent):
        if accent not in ACCENTS:
            return
        self.settings.set("accent", accent)
        self._apply_css()
        self.render_settings()

    def choose_background(self):
        dialog = Gtk.FileChooserDialog(
            title=self.t("choose_image"), parent=self,
            action=Gtk.FileChooserAction.OPEN,
        )
        dialog.add_buttons(
            self.t("cancel"), Gtk.ResponseType.CANCEL,
            self.t("choose_image"), Gtk.ResponseType.ACCEPT,
        )
        image_filter = Gtk.FileFilter()
        image_filter.set_name("Imágenes")
        for pattern in ("*.jpg", "*.jpeg", "*.png", "*.webp", "*.bmp"):
            image_filter.add_pattern(pattern)
        image_filter.add_mime_type("image/*")
        dialog.add_filter(image_filter)
        response = dialog.run()
        source = dialog.get_filename()
        dialog.destroy()
        if response != Gtk.ResponseType.ACCEPT or not source:
            return
        try:
            suffix = Path(source).suffix.lower()
            if suffix not in (".jpg", ".jpeg", ".png", ".webp", ".bmp"):
                suffix = ".jpg"
            dest = DATA_DIR / f"background{suffix}"
            old = self.settings.get("background")
            if old and Path(old) != dest:
                try:
                    Path(old).unlink()
                except OSError:
                    pass
            shutil.copy2(source, dest)
            self.settings.set("background", str(dest))
            self._refresh_background()
            self.render_settings()
        except Exception:
            pass

    def remove_background(self):
        old = self.settings.get("background")
        self.settings.set("background", None)
        if old:
            try:
                path = Path(old)
                if path.exists() and DATA_DIR in path.parents:
                    path.unlink()
            except OSError:
                pass
        try:
            self._bg_cache.unlink()
        except OSError:
            pass
        self._apply_css()
        self.render_settings()

    def _on_bg_dim(self, scale):
        self.settings.data["background_dim"] = int(scale.get_value())
        if getattr(self, "_bg_dim_label", None) is not None:
            self._bg_dim_label.set_text(f"{int(scale.get_value())}%")
        if self._bg_timeout is not None:
            GLib.source_remove(self._bg_timeout)
        self._bg_timeout = GLib.timeout_add(250, self._apply_bg_dim)

    def _apply_bg_dim(self):
        self._bg_timeout = None
        self.settings.save()
        self._refresh_background()
        return False

    # ------------------------------------------------------------- ecualizador
    def _page_eq(self):
        outer = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        head = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        head.set_margin_start(16)
        head.set_margin_end(16)
        head.set_margin_top(14)
        back = self._icon_button("go-previous-symbolic", self.t("back"), lambda: self.show_page("settings"))
        head.pack_start(back, False, False, 0)
        head.pack_start(self._label(self.t("equalizer"), "page-title"), True, True, 0)
        switch = Gtk.Switch()
        switch.set_active(bool(self.settings.get("eq_enabled", False)))
        switch.connect("notify::active", lambda sw, _p: self.set_eq_enabled(sw.get_active()))
        head.pack_end(switch, False, False, 0)
        head.pack_end(self._label(self.t("eq_enable"), "dim"), False, False, 8)
        outer.pack_start(head, False, False, 0)
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        content.set_margin_start(26)
        content.set_margin_end(26)
        content.set_margin_top(10)
        content.set_margin_bottom(24)
        content.pack_start(self._label(self.t("eq_enable_sub"), "dim"), False, False, 0)

        presets_label = self._label(self.t("eq_presets"), "section")
        presets_label.set_margin_top(8)
        content.pack_start(presets_label, False, False, 0)
        flow = Gtk.FlowBox()
        flow.set_selection_mode(Gtk.SelectionMode.NONE)
        flow.set_max_children_per_line(6)
        flow.set_column_spacing(6)
        flow.set_row_spacing(6)
        self.eq_preset_buttons = {}
        for key in ("flat", "rock", "pop", "jazz", "classical", "electronic", "vocal", "bass"):
            btn = Gtk.Button(label=self.t("eq_" + key))
            btn.get_style_context().add_class("chip")
            btn.set_relief(Gtk.ReliefStyle.NONE)
            btn.connect("clicked", lambda _b, k=key: self.apply_preset(k))
            flow.add(btn)
            self.eq_preset_buttons[key] = btn
        content.pack_start(flow, False, False, 0)

        card = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=4)
        card.get_style_context().add_class("settings-card")
        card.set_margin_top(8)
        self.eq_scales = []
        self.eq_value_labels = []
        bands = list(self.settings.get("eq_bands", EQ_PRESETS["flat"]))
        for index, freq in enumerate(EQ_FREQS):
            row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=10)
            row.get_style_context().add_class("settings-row")
            label = self._label(freq, "dim")
            label.set_size_request(52, -1)
            row.pack_start(label, False, False, 0)
            scale = Gtk.Scale.new_with_range(Gtk.Orientation.HORIZONTAL, -12, 12, 0.5)
            scale.set_draw_value(False)
            scale.set_value(float(bands[index]))
            scale.set_hexpand(True)
            scale.connect("value-changed", lambda s, i=index: self.on_eq_band(i, s.get_value()))
            row.pack_start(scale, True, True, 0)
            value = self._label(f"{bands[index]:+.1f} dB", "dim")
            value.set_size_request(64, -1)
            value.set_xalign(1.0)
            row.pack_end(value, False, False, 0)
            card.pack_start(row, False, False, 0)
            self.eq_scales.append(scale)
            self.eq_value_labels.append(value)
        content.pack_start(card, False, False, 0)

        footer = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        footer.pack_start(self._label(self.t("eq_hint"), "dim"), True, True, 0)
        reset = Gtk.Button(label=self.t("eq_reset"))
        reset.get_style_context().add_class("pill")
        reset.set_relief(Gtk.ReliefStyle.NONE)
        reset.connect("clicked", lambda *_: self.apply_preset("flat"))
        footer.pack_end(reset, False, False, 0)
        content.pack_start(footer, False, False, 0)
        scroll.add(content)
        outer.pack_start(scroll, True, True, 0)
        self.update_eq_preset_buttons()
        return outer

    def update_eq_preset_buttons(self):
        preset = self.settings.get("eq_preset", "custom")
        for key, btn in getattr(self, "eq_preset_buttons", {}).items():
            ctx = btn.get_style_context()
            if key == preset:
                ctx.add_class("active")
            else:
                ctx.remove_class("active")

    def set_eq_enabled(self, enabled):
        self.settings.set("eq_enabled", bool(enabled))
        self.player.apply_eq()

    def on_eq_band(self, index, value):
        if self._updating_eq:
            return
        bands = list(self.settings.get("eq_bands", EQ_PRESETS["flat"]))
        bands[index] = round(float(value) * 2) / 2
        self.settings.set("eq_bands", bands, save=False)
        self.settings.set("eq_preset", "custom", save=False)
        if hasattr(self, "eq_value_labels"):
            self.eq_value_labels[index].set_text(f"{bands[index]:+.1f} dB")
        if self._eq_save_source:
            GLib.source_remove(self._eq_save_source)
        self._eq_save_source = GLib.timeout_add(400, self._save_eq)
        self.player.apply_eq()
        self.update_eq_preset_buttons()

    def _save_eq(self):
        self._eq_save_source = None
        self.settings.save()
        return False

    def apply_preset(self, key):
        bands = list(EQ_PRESETS.get(key, EQ_PRESETS["flat"]))
        self.settings.set("eq_preset", key)
        self.settings.set("eq_bands", bands)
        self._updating_eq = True
        for index, scale in enumerate(getattr(self, "eq_scales", [])):
            scale.set_value(float(bands[index]))
            if hasattr(self, "eq_value_labels"):
                self.eq_value_labels[index].set_text(f"{bands[index]:+.1f} dB")
        self._updating_eq = False
        self.player.apply_eq()
        self.update_eq_preset_buttons()

    # ------------------------------------------------------------------ player
    def _build_player_bar(self):
        bar = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        bar.get_style_context().add_class("player")
        self.player_art = RoundedImage(None, 54, 54, 8, "now")
        bar.pack_start(self.player_art, False, False, 0)
        info = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=1)
        info.set_size_request(190, -1)
        self.player_title = self._label(self.t("nothing_playing"), "player-title", ellipsize=True)
        self.player_sub = self._label("", "player-sub", ellipsize=True)
        info.pack_start(self.player_title, False, False, 0)
        info.pack_start(self.player_sub, False, False, 0)
        bar.pack_start(info, False, False, 0)

        controls = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=2)
        self.shuffle_btn = self._icon_button("media-playlist-shuffle-symbolic", self.t("shuffle"),
                                             self.toggle_shuffle)
        controls.pack_start(self.shuffle_btn, False, False, 0)
        controls.pack_start(self._icon_button("media-skip-backward-symbolic", self.t("previous"),
                                              lambda: self.player.previous()), False, False, 0)
        self.player_play_btn = Gtk.Button()
        self.player_play_btn.get_style_context().add_class("play-btn")
        self.player_play_btn.set_relief(Gtk.ReliefStyle.NONE)
        self.player_play_img = Gtk.Image.new_from_icon_name("media-playback-start-symbolic", Gtk.IconSize.BUTTON)
        self.player_play_btn.set_image(self.player_play_img)
        self.player_play_btn.connect("clicked", lambda *_: self.player.toggle())
        controls.pack_start(self.player_play_btn, False, False, 0)
        controls.pack_start(self._icon_button("media-skip-forward-symbolic", self.t("next"),
                                              lambda: self.player.next()), False, False, 0)
        self.repeat_btn = self._icon_button("media-playlist-repeat-symbolic", self.t("repeat_off"),
                                            self.cycle_repeat)
        controls.pack_start(self.repeat_btn, False, False, 0)
        bar.pack_start(controls, False, False, 4)

        self.speed_btn = Gtk.Button(label=f"{float(self.settings.get('speed', 1.0)):g}×")
        self.speed_btn.get_style_context().add_class("icon-btn")
        self.speed_btn.set_relief(Gtk.ReliefStyle.NONE)
        self.speed_btn.set_tooltip_text(self.t("speed"))
        self.speed_btn.connect("clicked", lambda *_: self.show_speed())
        bar.pack_start(self.speed_btn, False, False, 0)
        self.speed_popover = self._build_speed_popover()
        self.speed_popover.set_relative_to(self.speed_btn)

        seek_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        self.time_now = self._label("0:00", "dim2")
        self.time_total = self._label("0:00", "dim2")
        self.seek_scale = Gtk.Scale.new_with_range(Gtk.Orientation.HORIZONTAL, 0, 1000, 1)
        self.seek_scale.set_draw_value(False)
        self.seek_scale.set_hexpand(True)
        self.seek_scale.connect("value-changed", self.on_seek_changed)
        self.seek_scale.connect("button-press-event", self._seek_press)
        self.seek_scale.connect("button-release-event", self._seek_release)
        seek_box.pack_start(self.time_now, False, False, 0)
        seek_box.pack_start(self.seek_scale, True, True, 0)
        seek_box.pack_end(self.time_total, False, False, 0)
        bar.pack_start(seek_box, True, True, 4)

        self.heart_btn = Gtk.Button()
        self.heart_btn.set_relief(Gtk.ReliefStyle.NONE)
        self.heart_btn.get_style_context().add_class("icon-btn")
        self.heart_btn.set_label("♡")
        self.heart_btn.get_style_context().add_class("fav-off")
        self.heart_btn.set_tooltip_text(self.t("favorites"))
        self.heart_btn.connect("clicked", lambda *_: self.toggle_current_favorite())
        bar.pack_start(self.heart_btn, False, False, 0)

        volume_icon = Gtk.Image.new_from_icon_name("audio-volume-high-symbolic", Gtk.IconSize.BUTTON)
        bar.pack_start(volume_icon, False, False, 0)
        self.volume_scale = Gtk.Scale.new_with_range(Gtk.Orientation.HORIZONTAL, 0, 100, 1)
        self.volume_scale.set_draw_value(False)
        self.volume_scale.set_value(int(self.settings.get("volume", 0.85) * 100))
        self.volume_scale.set_size_request(86, -1)
        self.volume_scale.connect("value-changed", lambda s: self.player.set_volume(s.get_value() / 100))
        bar.pack_start(self.volume_scale, False, False, 0)

        bar.pack_start(self._icon_button("view-list-symbolic", self.t("queue"), self.toggle_queue), False, False, 0)
        self.sleep_btn = Gtk.Button()
        self.sleep_btn.get_style_context().add_class("icon-btn")
        self.sleep_btn.set_relief(Gtk.ReliefStyle.NONE)
        self.sleep_btn.set_image(Gtk.Image.new_from_icon_name("alarm-symbolic", Gtk.IconSize.BUTTON))
        self.sleep_btn.set_tooltip_text(self.t("sleep_timer"))
        self.sleep_btn.connect("clicked", lambda *_: self.show_sleep())
        bar.pack_start(self.sleep_btn, False, False, 0)
        self.sleep_popover = self._build_sleep_popover()
        self.sleep_popover.set_relative_to(self.sleep_btn)
        bar.pack_start(self._icon_button("multimedia-volume-control-symbolic", self.t("equalizer"),
                                         lambda: self.show_page("eq")), False, False, 0)
        return bar

    def update_player_ui(self):
        if self.player_title is None:
            return
        track = self.player.current
        if track is None:
            self.player_title.set_text(self.t("nothing_playing"))
            self.player_sub.set_text("")
            self.player_art.set_path(None)
            if self.player_play_img is not None:
                self.player_play_img.set_from_icon_name("media-playback-start-symbolic", Gtk.IconSize.BUTTON)
            return
        self.player_title.set_text(track.title)
        self.player_sub.set_text(track.artist or self.t("unknown_artist"))
        self.player_art.set_path(track.art)
        playing = self.player.is_playing()
        if self.player_play_img is not None:
            self.player_play_img.set_from_icon_name(
                "media-playback-pause-symbolic" if playing else "media-playback-start-symbolic",
                Gtk.IconSize.BUTTON,
            )
        self._update_heart()
        if self.shuffle_btn is not None:
            ctx = self.shuffle_btn.get_style_context()
            if self.player.shuffle:
                ctx.add_class("active")
            else:
                ctx.remove_class("active")
        if self.repeat_btn is not None:
            icon = "media-playlist-repeat-song-symbolic" if self.player.repeat == 2 else "media-playlist-repeat-symbolic"
            self.repeat_btn.set_image(Gtk.Image.new_from_icon_name(icon, Gtk.IconSize.BUTTON))
            tooltip = {0: self.t("repeat_off"), 1: self.t("repeat"), 2: self.t("repeat_one")}[self.player.repeat]
            self.repeat_btn.set_tooltip_text(tooltip)
            ctx = self.repeat_btn.get_style_context()
            if self.player.repeat:
                ctx.add_class("active")
            else:
                ctx.remove_class("active")
        self._update_rows_current()
        self._update_seek_labels()

    def _update_heart(self):
        track = self.player.current
        if track is None or self.heart_btn is None:
            return
        favorite = track.id in set(self.settings.get("favorites", []))
        self.heart_btn.set_label("♥" if favorite else "♡")
        ctx = self.heart_btn.get_style_context()
        if favorite:
            ctx.add_class("fav-on")
            ctx.remove_class("fav-off")
        else:
            ctx.add_class("fav-off")
            ctx.remove_class("fav-on")

    def _update_rows_current(self):
        current = self.player.current
        current_id = current.id if current else None
        for tid, row in self.track_rows:
            try:
                ctx = row.get_style_context()
                if tid == current_id:
                    ctx.add_class("current")
                else:
                    ctx.remove_class("current")
            except Exception:
                pass

    def _update_seek_labels(self):
        if self.seek_scale is None:
            return
        duration = self.player.duration_ms()
        position = self.player.position_ms()
        self.time_now.set_text(fmt_time(position / 1000))
        self.time_total.set_text(fmt_time(duration / 1000))
        if not self._seek_dragging:
            self._updating_seek = True
            self.seek_scale.set_value(1000 * position / duration if duration > 0 else 0)
            self._updating_seek = False

    def on_seek_changed(self, scale):
        if self._updating_seek:
            return
        duration = self.player.duration_ms()
        if duration <= 0:
            return
        if self._seek_dragging:
            self.time_now.set_text(fmt_time(scale.get_value() / 1000 * duration / 1000))
            return
        self.player.seek_ms(int(scale.get_value() / 1000 * duration))
        self._update_seek_labels()

    def _seek_press(self, *_args):
        self._seek_dragging = True
        return False

    def _seek_release(self, scale, *_args):
        self._seek_dragging = False
        duration = self.player.duration_ms()
        if duration > 0:
            self.player.seek_ms(int(scale.get_value() / 1000 * duration))
        return False

    def _tick(self):
        try:
            if self.player.current is not None:
                self._update_seek_labels()
                playing = self.player.is_playing()
                if self.player_play_img is not None:
                    icon = "media-playback-pause-symbolic" if playing else "media-playback-start-symbolic"
                    name = self.player_play_img.get_icon_name()
                    if name != icon:
                        self.player_play_img.set_from_icon_name(icon, Gtk.IconSize.BUTTON)
        except Exception:
            pass
        return True

    def toggle_shuffle(self):
        self.player.set_shuffle(not self.player.shuffle)
        self.update_player_ui()

    def cycle_repeat(self):
        self.player.set_repeat((self.player.repeat + 1) % 3)
        self.update_player_ui()

    def toggle_current_favorite(self):
        if self.player.current:
            self.toggle_favorite(self.player.current)

    def on_player_change(self, reason, detail=None):
        if reason == "track":
            track = self.player.current
            if track and not self._restoring:
                self.library.register_play(track)
            self.update_player_ui()
            self._sync_video_page()
            self.render_home()
            if hasattr(self, "queue_revealer") and self.queue_revealer.get_reveal_child():
                self.refresh_queue()
        elif reason in ("state", "eos"):
            self.update_player_ui()
        elif reason == "error":
            print("Wurf playback error:", detail)
        elif reason == "eq":
            pass

    # ------------------------------------------------------------------ extras
    def choose_folder(self):
        dialog = Gtk.FileChooserDialog(
            title=self.t("add_folder"), parent=self,
            action=Gtk.FileChooserAction.SELECT_FOLDER,
        )
        dialog.add_buttons(self.t("cancel"), Gtk.ResponseType.CANCEL,
                           self.t("add_folder"), Gtk.ResponseType.OK)
        dialog.set_current_folder(str(Path.home()))
        response = dialog.run()
        path = dialog.get_filename()
        dialog.destroy()
        if response == Gtk.ResponseType.OK and path:
            self.library.add_folder(path)
            self.scan_library()

    def choose_files(self):
        dialog = Gtk.FileChooserDialog(
            title=self.t("add_files"), parent=self,
            action=Gtk.FileChooserAction.OPEN,
        )
        dialog.add_buttons(self.t("cancel"), Gtk.ResponseType.CANCEL, self.t("add_files"), Gtk.ResponseType.OK)
        dialog.set_select_multiple(True)
        filt = Gtk.FileFilter()
        filt.set_name("Audio")
        for ext in sorted(AUDIO_EXT):
            filt.add_pattern("*" + ext)
            filt.add_pattern("*" + ext.upper())
        dialog.add_filter(filt)
        response = dialog.run()
        files = dialog.get_filenames()
        dialog.destroy()
        if response == Gtk.ResponseType.OK and files:
            self.library.add_files(files)
            self.scan_library()

    def open_folder(self, folder):
        try:
            subprocess.Popen(["xdg-open", folder])
        except Exception:
            pass

    def remove_folder(self, folder):
        self.library.remove_folder(folder)
        self.render_home()
        self.render_library()
        self.render_settings()

    def scan_library(self):
        self.library.scan(on_progress=self._scan_progress, on_done=self._scan_done)

    def _scan_progress(self, done, total):
        if self.scan_label is not None:
            self.scan_label.set_text(self.t("scanning", done=done, total=total))
        return False

    def _scan_done(self):
        self.render_home()
        self.render_library()
        if self.current_page == "settings":
            self.render_settings()
        return False

    def _on_queue_activated(self, _listbox, row):
        track = getattr(row, "track", None)
        if track:
            self.player.play_track(track, self.player.queue)

    # ------------------------------------------------------- velocidad
    def _build_speed_popover(self):
        popover = Gtk.Popover()
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=4)
        box.set_margin_start(10)
        box.set_margin_end(10)
        box.set_margin_top(10)
        box.set_margin_bottom(10)
        box.pack_start(self._label(self.t("speed"), "small-title"), False, False, 4)
        current = float(self.settings.get("speed", 1.0))
        for value in (0.5, 0.75, 1.0, 1.25, 1.5, 2.0):
            btn = Gtk.Button(label=f"{value:g}×")
            btn.get_style_context().add_class("pill")
            if abs(value - current) < 0.01:
                btn.get_style_context().add_class("accent-btn")
            btn.set_relief(Gtk.ReliefStyle.NONE)
            btn.connect("clicked", lambda _b, v=value: self.set_speed(v))
            box.pack_start(btn, False, False, 0)
        box.show_all()
        popover.add(box)
        return popover

    def show_speed(self):
        if hasattr(self, "speed_popover"):
            self.speed_popover.popup()

    def set_speed(self, rate):
        self.player.set_rate(rate)
        self.settings.set("speed", rate)
        if self.speed_btn is not None:
            self.speed_btn.set_label(f"{float(rate):g}×")
        if hasattr(self, "speed_popover"):
            self.speed_popover.popdown()

    # ------------------------------------------------------- temporizador
    def _build_sleep_popover(self):
        popover = Gtk.Popover()
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=4)
        box.set_margin_start(10)
        box.set_margin_end(10)
        box.set_margin_top(10)
        box.set_margin_bottom(10)
        head = self._label(self.t("sleep_timer"), "small-title")
        box.pack_start(head, False, False, 4)
        for minutes in (0, 5, 10, 15, 30, 45, 60):
            label = self.t("sleep_off") if minutes == 0 else self.t("minutes", n=minutes)
            btn = Gtk.Button(label=label)
            btn.get_style_context().add_class("pill")
            btn.set_relief(Gtk.ReliefStyle.NONE)
            btn.connect("clicked", lambda _b, m=minutes: self.set_sleep(m))
            box.pack_start(btn, False, False, 0)
        box.show_all()
        popover.add(box)
        return popover

    def show_sleep(self):
        if not hasattr(self, "sleep_popover"):
            return
        self.sleep_popover.popup()

    def set_sleep(self, minutes):
        if self._sleep_source:
            GLib.source_remove(self._sleep_source)
            self._sleep_source = None
        self.sleep_minutes = minutes
        if minutes > 0:
            self._sleep_source = GLib.timeout_add_seconds(minutes * 60, self._sleep_trigger)
        if hasattr(self, "sleep_popover"):
            self.sleep_popover.popdown()

    def _sleep_trigger(self):
        self.player.pause()
        self.sleep_minutes = 0
        self._sleep_source = None
        self.update_player_ui()
        return False

    def _restore_session(self):
        track_id = self.settings.get("last_track")
        if not track_id:
            return
        tracks = self.library.all()
        try:
            index = next(i for i, t in enumerate(tracks) if t.id == track_id)
        except StopIteration:
            return
        position = int(self.settings.get("last_position", 0))
        self._restoring = True
        self.player.load(tracks, index, play=False, position_ms=position)
        self._restoring = False
        self.update_player_ui()

    def _on_destroy(self, *_args):
        try:
            self.player.shutdown()
        except Exception:
            pass


class WurfApp(Gtk.Application):
    def __init__(self):
        super().__init__(application_id=APP_ID)
        self.window = None
        self.mpris = None

    def do_activate(self):
        if self.window is not None:
            self.window.present()
            return
        import gi as _gi
        _gi.require_version("Gst", "1.0")
        from gi.repository import Gst
        Gst.init(None)
        self.settings = Settings()
        self.library = Library(self.settings)
        self.player = Player(
            self.settings,
            lambda reason, detail=None: self._player_changed(reason, detail),
        )
        self.window = WurfWindow(self, self.settings, self.library, self.player)
        try:
            self.mpris = setup_mpris(self.player, lambda: self.window)
        except Exception as exc:
            print("Wurf: MPRIS no disponible:", exc)
        self.window.present()

    def _player_changed(self, reason, detail=None):
        if self.window is not None:
            self.window.on_player_change(reason, detail)
        if self.mpris is not None:
            try:
                self.mpris.notify()
            except Exception:
                pass
