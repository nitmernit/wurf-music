"""Wurf - núcleo: biblioteca local, reproductor GStreamer y ajustes."""

from __future__ import annotations

import hashlib
import json
import os
import random
import subprocess
import threading
import time
import uuid
from dataclasses import asdict, dataclass
from pathlib import Path

import gi

gi.require_version("Gst", "1.0")
from gi.repository import GLib, Gst  # noqa: E402

APP_NAME = "Wurf"
APP_ID = "com.wurf.Wurf"
VERSION = "1.0.0"
DESKTOP_ID = "wurf"

HOME = Path.home()
DATA_DIR = Path(os.environ.get("XDG_DATA_HOME", HOME / ".local" / "share")) / "wurf"
CACHE_DIR = Path(os.environ.get("XDG_CACHE_HOME", HOME / ".cache")) / "wurf"
ART_DIR = CACHE_DIR / "art"
SETTINGS_FILE = DATA_DIR / "settings.json"
LIBRARY_FILE = DATA_DIR / "library.json"

AUDIO_EXT = {
    ".mp3", ".m4a", ".m4b", ".mp4", ".aac", ".flac", ".ogg", ".oga",
    ".opus", ".wav", ".wave", ".webm", ".mkv", ".mka", ".3gp", ".aiff", ".aif",
    ".m4v", ".mov",
}
VIDEO_EXT = {".mp4", ".m4v", ".mkv", ".webm", ".mov", ".3gp"}

EQ_FREQS = ["29 Hz", "59 Hz", "119 Hz", "237 Hz", "474 Hz", "947 Hz", "1.9 kHz", "3.8 kHz", "7.5 kHz", "15 kHz"]
EQ_PRESETS = {
    "flat":        [0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
    "rock":        [5, 4, 2, -1, -1, 0, 2, 3, 4, 5],
    "pop":         [-1, 1, 3, 4, 2, 0, -1, -1, 0, 1],
    "jazz":        [4, 3, 1, 2, 3, 3, 2, 1, 2, 3],
    "classical":   [4, 3, 2, 1, 0, 0, 1, 2, 3, 4],
    "electronic":  [5, 4, 2, 1, 0, 1, 2, 3, 4, 5],
    "vocal":       [-2, -1, 0, 2, 4, 4, 3, 1, 0, -1],
    "bass":        [8, 6, 4, 2, 0, 0, 0, 0, 0, 0],
}


def ensure_dirs() -> None:
    for path in (DATA_DIR, CACHE_DIR, ART_DIR):
        path.mkdir(parents=True, exist_ok=True)


def read_json(path: Path, default):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception:
        return default


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_name(path.name + ".tmp")
    tmp.write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
    tmp.replace(path)


def track_id(path: str) -> str:
    return hashlib.sha1(path.encode("utf-8")).hexdigest()[:16]


def music_dir() -> Path | None:
    for name in ("Música", "Music"):
        candidate = HOME / name
        if candidate.exists():
            return candidate
    return None


def default_settings() -> dict:
    lang = (os.environ.get("LANGUAGE") or os.environ.get("LANG") or "").lower()
    language = "es" if lang.startswith("es") else ("en" if lang.startswith("en") else "es")
    folders = []
    md = music_dir()
    if md is not None:
        folders.append(str(md))
    return {
        "language": language,
        "first_run": True,
        "folders": folders,
        "files": [],
        "hidden": [],
        "volume": 0.85,
        "eq_enabled": False,
        "eq_preset": "flat",
        "eq_bands": EQ_PRESETS["flat"][:],
        "repeat": 0,
        "shuffle": False,
        "speed": 1.0,
        "last_track": None,
        "last_position": 0,
        "recent": [],
        "favorites": [],
        "playlists": [],
        "accent": "green",
        "background": None,
        "background_dim": 55,
    }


class Settings:
    def __init__(self) -> None:
        ensure_dirs()
        data = read_json(SETTINGS_FILE, {})
        self.data = default_settings()
        if isinstance(data, dict):
            self.data.update(data)
        self._save_timer = None

    def get(self, key, default=None):
        return self.data.get(key, default)

    def set(self, key, value, save: bool = True) -> None:
        self.data[key] = value
        if save:
            self.save()

    def save(self) -> None:
        write_json(SETTINGS_FILE, self.data)


@dataclass
class Track:
    id: str
    path: str
    title: str
    artist: str
    album: str
    duration: float
    art: str | None
    mtime: float
    size: int
    has_video: bool = False

    @property
    def folder(self) -> str:
        return str(Path(self.path).parent)

    def to_dict(self) -> dict:
        return asdict(self)


def _probe(path: str) -> dict:
    try:
        proc = subprocess.run(
            ["ffprobe", "-v", "error", "-print_format", "json", "-show_format", "-show_streams", path],
            capture_output=True, text=True, timeout=20,
        )
        return json.loads(proc.stdout or "{}")
    except Exception:
        return {}


def _folder_cover(folder: Path) -> str | None:
    names = {"cover.jpg", "cover.jpeg", "cover.png", "folder.jpg", "folder.png",
             "front.jpg", "front.jpeg", "front.png", "album.jpg", "artwork.jpg"}
    try:
        for item in folder.iterdir():
            if item.is_file() and item.name.lower() in names:
                return str(item)
    except Exception:
        pass
    return None


def _extract_cover(path: str, tid: str, streams: list) -> str | None:
    has_pic = False
    for stream in streams:
        if stream.get("codec_type") == "video":
            disp = stream.get("disposition") or {}
            if disp.get("attached_pic") == 1 or stream.get("codec_name") in ("mjpeg", "png", "bmp"):
                has_pic = True
                break
    if not has_pic:
        return None
    target = ART_DIR / f"{tid}.jpg"
    if target.exists() and target.stat().st_size > 0:
        return str(target)
    try:
        subprocess.run(
            ["ffmpeg", "-v", "error", "-y", "-i", path, "-map", "0:v:0", "-an",
             "-c:v", "mjpeg", "-q:v", "3", "-frames:v", "1", str(target)],
            capture_output=True, timeout=25,
        )
    except Exception:
        return None
    if target.exists() and target.stat().st_size > 0:
        return str(target)
    return None


def probe_track(path: str, stat: os.stat_result | None = None) -> Track | None:
    stat = stat or os.stat(path)
    data = _probe(path)
    fmt = data.get("format") or {}
    streams = data.get("streams") or []
    audio = next((s for s in streams if s.get("codec_type") == "audio"), None)
    if audio is None:
        return None
    tags: dict = {}
    for source in ((fmt.get("tags") or {}), (audio.get("tags") or {})):
        for key, value in source.items():
            if value:
                tags[str(key).lower()] = str(value)

    duration = 0.0
    try:
        duration = float(fmt.get("duration") or audio.get("duration") or 0)
    except Exception:
        duration = 0.0

    tid = track_id(path)
    folder = Path(path).parent
    title = (tags.get("title") or "").strip() or Path(path).stem
    artist = (tags.get("artist") or tags.get("album_artist") or "").strip()
    album = (tags.get("album") or "").strip()
    art = _folder_cover(folder) or _extract_cover(path, tid, streams)
    has_video = any(
        stream.get("codec_type") == "video"
        and (stream.get("disposition") or {}).get("attached_pic") != 1
        for stream in streams
    )
    return Track(
        id=tid, path=path, title=title, artist=artist, album=album,
        duration=duration, art=art, mtime=stat.st_mtime, size=stat.st_size,
        has_video=has_video,
    )


class Library:
    def __init__(self, settings: Settings) -> None:
        self.settings = settings
        self.tracks: list[Track] = []
        self.by_id: dict[str, Track] = {}
        self.scanning = False
        self.progress = (0, 0)
        self.load()

    def load(self) -> None:
        data = read_json(LIBRARY_FILE, {"tracks": []})
        tracks = []
        for raw in data.get("tracks", []):
            try:
                if "has_video" not in raw:
                    raw["has_video"] = Path(raw.get("path", "")).suffix.lower() in VIDEO_EXT
                if Path(raw["path"]).exists():
                    tracks.append(Track(**raw))
            except Exception:
                continue
        self.tracks = sorted(tracks, key=lambda t: (t.title.lower(), t.artist.lower()))
        self.by_id = {t.id: t for t in self.tracks}

    def save(self) -> None:
        write_json(LIBRARY_FILE, {"tracks": [t.to_dict() for t in self.tracks]})

    def _reindex(self) -> None:
        self.by_id = {t.id: t for t in self.tracks}

    def configured_paths(self) -> list[str]:
        folders = [f for f in self.settings.get("folders", []) if Path(f).is_dir()]
        files = [f for f in self.settings.get("files", []) if Path(f).is_file()]
        return folders, files

    def add_folder(self, folder: str) -> None:
        folder = str(Path(folder).expanduser().resolve())
        folders = [f for f in self.settings.get("folders", []) if f != folder]
        folders.append(folder)
        self.settings.set("folders", folders)

    def remove_folder(self, folder: str) -> None:
        folders = [f for f in self.settings.get("folders", []) if f != folder]
        self.settings.set("folders", folders)
        self.tracks = [t for t in self.tracks if not t.path.startswith(folder + os.sep)]
        self._reindex()
        self.save()

    def add_files(self, files: list[str]) -> None:
        current = list(self.settings.get("files", []))
        for f in files:
            f = str(Path(f).expanduser().resolve())
            if f not in current and Path(f).is_file():
                current.append(f)
        self.settings.set("files", current)

    def hide(self, track: Track) -> None:
        hidden = set(self.settings.get("hidden", []))
        hidden.add(track.path)
        self.settings.set("hidden", sorted(hidden))
        self.tracks = [t for t in self.tracks if t.id != track.id]
        self._reindex()
        self.save()

    def scan(self, on_progress=None, on_done=None) -> None:
        if self.scanning:
            return
        self.scanning = True
        thread = threading.Thread(target=self._scan_worker, args=(on_progress, on_done), daemon=True)
        thread.start()

    def _scan_worker(self, on_progress, on_done) -> None:
        folders, files = self.configured_paths()
        hidden = set(self.settings.get("hidden", []))
        paths: list[str] = []
        seen = set()
        for file in files:
            if file not in hidden and file not in seen:
                seen.add(file)
                paths.append(file)
        for folder in folders:
            for root, dirs, names in os.walk(folder):
                dirs[:] = [d for d in dirs if not d.startswith(".")]
                for name in names:
                    if name.startswith("."):
                        continue
                    if Path(name).suffix.lower() not in AUDIO_EXT:
                        continue
                    full = os.path.join(root, name)
                    if full in hidden or full in seen:
                        continue
                    seen.add(full)
                    paths.append(full)
                    if len(paths) >= 20000:
                        break
                if len(paths) >= 20000:
                    break
        total = len(paths)
        existing = {t.path: t for t in self.tracks}
        result: list[Track] = []
        for index, path in enumerate(paths, start=1):
            try:
                st = os.stat(path)
            except OSError:
                continue
            old = existing.get(path)
            needs_probe = old is None or old.mtime != st.st_mtime or old.size != st.st_size
            if old is not None and Path(path).suffix.lower() in VIDEO_EXT and not old.has_video:
                needs_probe = True
            if not needs_probe:
                result.append(old)
            else:
                track = probe_track(path, st)
                if track:
                    result.append(track)
            if on_progress and (index % 10 == 0 or index == total):
                self.progress = (index, total)
                GLib.idle_add(on_progress, index, total)
        self.tracks = sorted(result, key=lambda t: (t.title.lower(), t.artist.lower()))
        self._reindex()
        self.save()
        self.scanning = False
        if on_done:
            GLib.idle_add(on_done)

    # consultas
    def all(self) -> list[Track]:
        return list(self.tracks)

    def favorites(self) -> list[Track]:
        favs = set(self.settings.get("favorites", []))
        return [t for t in self.tracks if t.id in favs]

    # ----- listas de reproducción -----
    def playlists(self) -> list[dict]:
        raw = self.settings.get("playlists", [])
        if not isinstance(raw, list):
            return []
        result = []
        for item in raw:
            if not isinstance(item, dict):
                continue
            pid = str(item.get("id") or "").strip()
            name = str(item.get("name") or "").strip()
            if not pid or not name:
                continue
            ids = [str(tid) for tid in item.get("tracks", []) if str(tid)]
            result.append({"id": pid, "name": name, "tracks": ids})
        return result

    def playlist_by_id(self, playlist_id: str) -> dict | None:
        return next((p for p in self.playlists() if p["id"] == playlist_id), None)

    def playlist_tracks(self, playlist_id: str) -> list[Track]:
        playlist = self.playlist_by_id(playlist_id)
        if playlist is None:
            return []
        return [self.by_id[tid] for tid in playlist["tracks"] if tid in self.by_id]

    def _save_playlists(self, playlists: list[dict]) -> None:
        self.settings.set("playlists", playlists)

    def create_playlist(self, name: str) -> dict | None:
        name = " ".join(str(name or "").split()).strip()
        if not name:
            return None
        playlists = self.playlists()
        playlist = {"id": uuid.uuid4().hex[:10], "name": name, "tracks": []}
        playlists.append(playlist)
        self._save_playlists(playlists)
        return playlist

    def rename_playlist(self, playlist_id: str, name: str) -> bool:
        name = " ".join(str(name or "").split()).strip()
        if not name:
            return False
        playlists = self.playlists()
        found = False
        for playlist in playlists:
            if playlist["id"] == playlist_id:
                playlist["name"] = name
                found = True
                break
        if found:
            self._save_playlists(playlists)
        return found

    def delete_playlist(self, playlist_id: str) -> bool:
        playlists = self.playlists()
        filtered = [p for p in playlists if p["id"] != playlist_id]
        if len(filtered) == len(playlists):
            return False
        self._save_playlists(filtered)
        return True

    def add_to_playlist(self, playlist_id: str, tracks: Track | list[Track]) -> bool:
        if isinstance(tracks, Track):
            tracks = [tracks]
        playlist = self.playlist_by_id(playlist_id)
        if playlist is None:
            return False
        ids = list(playlist["tracks"])
        for track in tracks:
            if track.id not in ids:
                ids.append(track.id)
        playlist["tracks"] = ids
        playlists = [p if p["id"] != playlist_id else playlist for p in self.playlists()]
        self._save_playlists(playlists)
        return True

    def remove_from_playlist(self, playlist_id: str, track_id: str) -> bool:
        playlist = self.playlist_by_id(playlist_id)
        if playlist is None:
            return False
        playlist["tracks"] = [tid for tid in playlist["tracks"] if tid != track_id]
        playlists = [p if p["id"] != playlist_id else playlist for p in self.playlists()]
        self._save_playlists(playlists)
        return True

    def recent(self) -> list[Track]:
        out = []
        for tid in self.settings.get("recent", []):
            track = self.by_id.get(tid)
            if track:
                out.append(track)
        return out

    def albums(self) -> list[dict]:
        groups: dict[tuple, list[Track]] = {}
        for track in self.tracks:
            key = (track.album or "", track.artist or "")
            groups.setdefault(key, []).append(track)
        result = []
        for (album, artist), tracks in groups.items():
            art = next((t.art for t in tracks if t.art), None)
            result.append({
                "album": album, "artist": artist, "tracks": tracks, "art": art,
            })
        result.sort(key=lambda a: ((a["album"] or "\uffff").lower(), a["artist"].lower()))
        return result

    def artists(self) -> list[dict]:
        groups: dict[str, list[Track]] = {}
        for track in self.tracks:
            groups.setdefault(track.artist or "", []).append(track)
        result = []
        for artist, tracks in groups.items():
            art = next((t.art for t in tracks if t.art), None)
            result.append({"artist": artist, "tracks": tracks, "art": art})
        result.sort(key=lambda a: (a["artist"] or "\uffff").lower())
        return result

    def register_play(self, track: Track) -> None:
        recent = [tid for tid in self.settings.get("recent", []) if tid != track.id]
        recent.insert(0, track.id)
        self.settings.set("recent", recent[:40])
        self.settings.set("last_track", track.id)
        self.settings.set("last_position", 0)


class Player:
    """Reproductor basado en playbin + equalizer-10bands."""

    def __init__(self, settings: Settings, on_change=None) -> None:
        self.settings = settings
        self.on_change = on_change or (lambda reason: None)
        self.playbin = Gst.ElementFactory.make("playbin", "wurf-playbin")
        self.eq = Gst.ElementFactory.make("equalizer-10bands", "wurf-eq")
        if self.playbin is None:
            raise RuntimeError("No se pudo crear playbin (GStreamer)")
        # El vídeo se muestra dentro de la ventana con un sink GTK embebido.
        # Si la interfaz no instala uno, se usa un fakesink para no abrir ventanas.
        self.video_sink = None
        fake_video = Gst.ElementFactory.make("fakesink", "wurf-fake-video")
        if fake_video is not None:
            try:
                fake_video.set_property("sync", False)
            except Exception:
                pass
            self.playbin.set_property("video-sink", fake_video)
        try:
            self.playbin.set_property(
                "flags", Gst.PlayFlags.AUDIO | Gst.PlayFlags.VIDEO | Gst.PlayFlags.SOFT_VOLUME
            )
        except Exception:
            pass
        self.playbin.set_property("vis-plugin", None)
        if self.eq is not None:
            self.playbin.set_property("audio-filter", self.eq)
        self.queue: list[Track] = []
        self.index = -1
        self.order: list[int] = []
        self.order_pos = -1
        self.repeat = int(settings.get("repeat", 0))
        self.shuffle = bool(settings.get("shuffle", False))
        self.rate = float(settings.get("speed", 1.0) or 1.0)
        self.volume = float(settings.get("volume", 0.85))
        self.playbin.set_property("volume", self.volume)
        self._seeking = False
        self._pending_seek = 0
        self._apply_eq()

        bus = self.playbin.get_bus()
        bus.add_signal_watch()
        bus.connect("message::eos", self._on_eos)
        bus.connect("message::error", self._on_error)
        bus.connect("message::state-changed", self._on_state)
        self.playbin.connect("about-to-finish", self._on_about_to_finish)

    # ----- cola -----
    @property
    def current(self) -> Track | None:
        if 0 <= self.index < len(self.queue):
            return self.queue[self.index]
        return None

    def set_video_sink(self, sink) -> None:
        """Instala un sink de vídeo embebible (gtksink/gtkglsink)."""
        if sink is None:
            return
        self.video_sink = sink
        try:
            self.playbin.set_property("video-sink", sink)
        except Exception:
            pass

    def _build_order(self, start: int) -> None:
        indices = list(range(len(self.queue)))
        if self.shuffle and len(indices) > 1:
            rest = [i for i in indices if i != start]
            random.shuffle(rest)
            self.order = [start] + rest
        else:
            self.order = indices
        self.order_pos = self.order.index(start) if start in self.order else 0

    def load(self, tracks: list[Track], start_index: int = 0, play: bool = True,
             position_ms: int = 0) -> None:
        if not tracks:
            return
        self.queue = list(tracks)
        self.index = max(0, min(start_index, len(tracks) - 1))
        self._build_order(self.index)
        self._set_uri(play=play, position_ms=position_ms)

    def _set_uri(self, play: bool, position_ms: int = 0) -> None:
        track = self.current
        if track is None:
            return
        self.playbin.set_state(Gst.State.NULL)
        self.playbin.set_property("uri", Gst.filename_to_uri(track.path))
        self.playbin.set_state(Gst.State.PLAYING if play else Gst.State.PAUSED)
        self._pending_seek = max(0, int(position_ms))
        if self._pending_seek:
            GLib.timeout_add(350, self._seek_pending)
        if abs(self.rate - 1.0) > 0.01:
            GLib.timeout_add(300, self._apply_rate)
        self.settings.set("last_track", track.id)
        self._notify("track")

    def _apply_rate(self):
        if self.current is not None:
            self.set_rate(self.rate)
        return False

    def set_rate(self, rate: float) -> None:
        """Cambia la velocidad de reproducción conservando la posición."""
        try:
            rate = max(0.5, min(2.0, float(rate)))
        except Exception:
            rate = 1.0
        self.rate = rate
        self.settings.set("speed", rate)
        position = self.position_ms()
        try:
            self.playbin.seek(
                rate,
                Gst.SeekFlags.FLUSH | Gst.SeekFlags.KEY_UNIT,
                Gst.SeekType.SET,
                int(position) * 1_000_000,
                Gst.SeekType.NONE,
                -1,
            )
        except Exception:
            pass

    def _seek_pending(self):
        pos, self._pending_seek = self._pending_seek, 0
        if pos > 0 and self.current is not None:
            self.seek_ms(pos)
        return False

    def play_track(self, track: Track, context: list[Track] | None = None,
                   play: bool = True) -> None:
        context = context or [track]
        try:
            start = next(i for i, t in enumerate(context) if t.id == track.id)
        except StopIteration:
            context = [track]
            start = 0
        self.load(context, start, play=play)

    def toggle(self) -> None:
        state = self.playbin.get_state(0)[1]
        if state == Gst.State.PLAYING:
            self.playbin.set_state(Gst.State.PAUSED)
        else:
            if self.current is None:
                return
            self.playbin.set_state(Gst.State.PLAYING)

    def pause(self) -> None:
        self.playbin.set_state(Gst.State.PAUSED)

    def stop(self) -> None:
        self.playbin.set_state(Gst.State.NULL)

    def add_next(self, track: Track) -> None:
        """Inserta una pista justo después de la actual."""
        if self.current is None:
            self.queue = [track]
            self.index = 0
            self._build_order(0)
            self._set_uri(play=True)
            return
        insert_at = self.index + 1
        self.queue.insert(insert_at, track)
        self.order = [i + 1 if i >= insert_at else i for i in self.order]
        self.order.insert(self.order_pos + 1, insert_at)

    def add_to_queue(self, track: Track) -> None:
        self.queue.append(track)
        self.order.append(len(self.queue) - 1)

    def _peek_next(self, auto: bool) -> tuple[int | None, int]:
        if not self.queue:
            return None, self.order_pos
        if auto and self.repeat == 2:
            return self.index, self.order_pos
        if self.order_pos + 1 < len(self.order):
            return self.order[self.order_pos + 1], self.order_pos + 1
        if self.repeat == 1:
            return self.order[0], 0
        return None, self.order_pos

    def next(self, auto: bool = False) -> None:
        nxt, pos = self._peek_next(auto)
        if nxt is None:
            if auto:
                self.playbin.set_state(Gst.State.NULL)
                self._notify("eos")
            return
        self.order_pos = pos
        self.index = nxt
        self._set_uri(play=True)

    def previous(self) -> None:
        if self.position_ms() > 3000 or self.order_pos <= 0:
            self.seek_ms(0)
            return
        self.order_pos -= 1
        self.index = self.order[self.order_pos]
        self._set_uri(play=True)

    def _on_about_to_finish(self, _playbin) -> None:
        nxt, pos = self._peek_next(auto=True)
        if nxt is None:
            return
        self.order_pos = pos
        self.index = nxt
        track = self.current
        if track is None:
            return
        self.playbin.set_property("uri", Gst.filename_to_uri(track.path))
        self.settings.set("last_track", track.id)
        self.settings.set("last_position", 0)
        self._notify("track")

    def _on_eos(self, _bus, _msg) -> None:
        # Solo llega cuando no hubo encadenado por about-to-finish.
        self.playbin.set_state(Gst.State.NULL)
        self._notify("eos")
        self._notify("state")

    def _on_error(self, _bus, msg) -> None:
        err, debug = msg.parse_error()
        self._notify("error", f"{err.message}")
        self.playbin.set_state(Gst.State.NULL)

    def _on_state(self, _bus, _msg) -> None:
        self._notify("state")

    # ----- controles -----
    def state_name(self) -> str:
        state = self.playbin.get_state(0)[1]
        if state == Gst.State.PLAYING:
            return "playing"
        if state == Gst.State.PAUSED:
            return "paused"
        return "stopped"

    def is_playing(self) -> bool:
        return self.state_name() == "playing"

    def position_ms(self) -> int:
        ok, ns = self.playbin.query_position(Gst.Format.TIME)
        return int(ns / 1_000_000) if ok and ns > 0 else 0

    def duration_ms(self) -> int:
        ok, ns = self.playbin.query_duration(Gst.Format.TIME)
        if ok and ns > 0:
            return int(ns / 1_000_000)
        track = self.current
        return int(track.duration * 1000) if track else 0

    def seek_ms(self, position: int) -> None:
        duration = self.duration_ms()
        position = max(0, min(position, duration - 500 if duration > 500 else position))
        self.playbin.seek_simple(
            Gst.Format.TIME,
            Gst.SeekFlags.FLUSH | Gst.SeekFlags.KEY_UNIT,
            int(position) * 1_000_000,
        )

    def set_volume(self, volume: float) -> None:
        self.volume = max(0.0, min(1.0, float(volume)))
        self.playbin.set_property("volume", self.volume)
        self.settings.set("volume", self.volume)
        self._notify("volume")

    def set_repeat(self, mode: int) -> None:
        self.repeat = int(mode) % 3
        self.settings.set("repeat", self.repeat)

    def set_shuffle(self, enabled: bool) -> None:
        self.shuffle = bool(enabled)
        self.settings.set("shuffle", self.shuffle)
        if self.current is not None:
            self._build_order(self.index)

    def _apply_eq(self) -> None:
        if self.eq is None:
            return
        enabled = bool(self.settings.get("eq_enabled", False))
        bands = self.settings.get("eq_bands", EQ_PRESETS["flat"])
        if not isinstance(bands, list) or len(bands) != 10:
            bands = EQ_PRESETS["flat"]
        for i in range(10):
            value = float(bands[i]) if enabled else 0.0
            try:
                self.eq.set_property(f"band{i}", max(-24.0, min(12.0, value)))
            except Exception:
                pass
        self._notify("eq")

    def apply_eq(self) -> None:
        self._apply_eq()

    def _notify(self, reason: str, detail: str | None = None) -> None:
        try:
            self.on_change(reason, detail)
        except TypeError:
            self.on_change(reason)

    def shutdown(self) -> None:
        track = self.current
        if track:
            self.settings.set("last_track", track.id, save=False)
            self.settings.set("last_position", self.position_ms(), save=False)
        self.settings.set("volume", self.volume, save=True)
        self.playbin.set_state(Gst.State.NULL)


# ---------------------------------------------------------------------------
# MPRIS2: integración con las teclas multimedia y el applet de sonido de Cinnamon
# ---------------------------------------------------------------------------

def setup_mpris(player: Player, window_getter):
    try:
        import dbus
        import dbus.service
        from dbus.mainloop.glib import DBusGMainLoop

        DBusGMainLoop(set_as_default=True)

        class Mpris(dbus.service.Object):
            IFACE = "org.mpris.MediaPlayer2"
            PLAYER_IFACE = "org.mpris.MediaPlayer2.Player"
            PATH = "/org/mpris/MediaPlayer2"

            def __init__(self):
                self.bus = dbus.SessionBus()
                self.name = dbus.service.BusName("org.mpris.MediaPlayer2.wurf", self.bus)
                super().__init__(self.bus, self.PATH)

            # --- propiedades ---
            def _props(self) -> dict:
                track = player.current
                status = {"playing": "Playing", "paused": "Paused"}.get(player.state_name(), "Stopped")
                meta = {
                    "mpris:trackid": dbus.ObjectPath(f"/com/wurf/track/{track.id}") if track else dbus.ObjectPath("/org/mpris/MediaPlayer2/TrackList/NoTrack"),
                    "xesam:title": track.title if track else "",
                    "xesam:artist": dbus.Array([track.artist] if track and track.artist else [], signature="s"),
                    "xesam:album": track.album if track else "",
                }
                if track:
                    meta["mpris:length"] = dbus.Int64(int(track.duration * 1_000_000))
                    if track.art:
                        meta["mpris:artUrl"] = "file://" + track.art
                return {
                    "PlaybackStatus": status,
                    "Metadata": dbus.Dictionary(meta, signature="sv"),
                    "Position": dbus.Int64(player.position_ms() * 1000),
                    "Volume": dbus.Double(player.volume),
                    "CanPlay": True, "CanPause": True, "CanGoNext": True,
                    "CanGoPrevious": True, "CanSeek": True, "CanControl": True,
                    "Rate": dbus.Double(1.0), "MinimumRate": dbus.Double(1.0),
                    "MaximumRate": dbus.Double(1.0),
                }

            def _root_props(self) -> dict:
                return {
                    "Identity": "Wurf",
                    "CanQuit": True,
                    "CanRaise": True,
                    "HasTrackList": False,
                    "DesktopEntry": "wurf",
                    "SupportedUriSchemes": dbus.Array(["file"], signature="s"),
                    "SupportedMimeTypes": dbus.Array(
                        ["audio/mpeg", "audio/flac", "audio/ogg", "audio/mp4"], signature="s"
                    ),
                }

            def _interface_props(self, interface: str) -> dict:
                if interface == self.IFACE:
                    return self._root_props()
                if interface == self.PLAYER_IFACE:
                    return self._props()
                return {}

            def notify(self):
                try:
                    props = self._props()
                    self.PropertiesChanged(
                        self.PLAYER_IFACE,
                        {"PlaybackStatus": props["PlaybackStatus"], "Metadata": props["Metadata"]},
                        dbus.Array([], signature="s"),
                    )
                except Exception:
                    pass

            @dbus.service.method("org.freedesktop.DBus.Properties", in_signature="ss", out_signature="v")
            def Get(self, interface, prop):
                props = self._interface_props(interface)
                if prop not in props:
                    raise dbus.DBusException("Unknown property: " + str(prop))
                return props[prop]

            @dbus.service.method("org.freedesktop.DBus.Properties", in_signature="s", out_signature="a{sv}")
            def GetAll(self, interface):
                return dbus.Dictionary(self._interface_props(interface), signature="sv")

            @dbus.service.method("org.freedesktop.DBus.Properties", in_signature="ssv")
            def Set(self, interface, prop, value):
                if prop == "Volume":
                    player.set_volume(float(value))

            @dbus.service.signal("org.freedesktop.DBus.Properties", signature="sa{sv}as")
            def PropertiesChanged(self, interface, changed, invalidated):
                pass

            @dbus.service.method("org.mpris.MediaPlayer2", in_signature="", out_signature="")
            def Raise(self):
                w = window_getter()
                if w:
                    w.present()

            @dbus.service.method("org.mpris.MediaPlayer2", in_signature="", out_signature="")
            def Quit(self):
                w = window_getter()
                if w:
                    w.close()

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="", out_signature="")
            def Play(self): player.playbin.set_state(Gst.State.PLAYING)

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="", out_signature="")
            def Pause(self): player.pause()

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="", out_signature="")
            def PlayPause(self): player.toggle()

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="", out_signature="")
            def Stop(self): player.stop()

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="", out_signature="")
            def Next(self): player.next()

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="", out_signature="")
            def Previous(self): player.previous()

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="x", out_signature="")
            def Seek(self, offset): player.seek_ms(player.position_ms() + int(offset / 1000))

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="ox", out_signature="")
            def SetPosition(self, track_id_path, position):
                player.seek_ms(int(position / 1000))

            @dbus.service.method("org.mpris.MediaPlayer2.Player", in_signature="s", out_signature="")
            def OpenUri(self, uri):
                pass

        return Mpris()
    except Exception as exc:  # sin MPRIS el reproductor sigue funcionando
        print("Wurf: MPRIS no disponible:", exc)
        return None
