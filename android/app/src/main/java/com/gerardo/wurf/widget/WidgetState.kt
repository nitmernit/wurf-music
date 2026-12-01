package com.gerardo.wurf.widget

import android.content.Context

/** Estado mínimo que el widget puede leer sin conectarse al servicio. */
object WidgetState {

    private const val PREFS = "wurf_widget"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "playing"

    data class State(
        val title: String,
        val artist: String,
        val playing: Boolean
    )

    fun read(context: Context): State {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return State(
            title = prefs.getString(KEY_TITLE, "").orEmpty(),
            artist = prefs.getString(KEY_ARTIST, "").orEmpty(),
            playing = prefs.getBoolean(KEY_PLAYING, false)
        )
    }

    fun write(context: Context, title: String, artist: String, playing: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, title.take(120))
            .putString(KEY_ARTIST, artist.take(120))
            .putBoolean(KEY_PLAYING, playing)
            .apply()
    }

    fun clear(context: Context) = write(context, "", "", false)
}
