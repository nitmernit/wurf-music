#!/usr/bin/python3
"""Wurf - reproductor de música local para Linux Mint."""

import sys
from pathlib import Path

BASE = Path(__file__).resolve().parent
if str(BASE) not in sys.path:
    sys.path.insert(0, str(BASE))

import gi  # noqa: E402

gi.require_version("Gtk", "3.0")
from gi.repository import GLib  # noqa: E402

from ui import WurfApp  # noqa: E402


def main() -> int:
    GLib.set_prgname("wurf")
    GLib.set_application_name("Wurf")
    app = WurfApp()
    return app.run(sys.argv)


if __name__ == "__main__":
    sys.exit(main())
