package com.lyricsflow.player.ui.widgets.glass

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * SF Symbols icon system with inline SVG path data (no Material Icons, no font files needed).
 * Paths ported from Glasmio's `GlasmioSidebarToggleGlyph` and standard SF Symbols shapes.
 */
object SfSymbolPaths {
    val shuffle = ImageVector.Builder(
        name = "SF Symbols.Shuffle", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12.357 11.293 8.645 7.58l3.707-3.707-1.414-1.414L6.05 5.147l-4.793 4.793 1.414 1.414L8.645 8.86l3.707 3.707 1.414-1.414z"
        )
    ).build()
    val backward = ImageVector.Builder(
        name = "SF Symbols.Backward", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M11.18 10.19a.75.75 0 0 1 0-1.38l4-3a.75.75 0 0 1 1.06 1.08l-3.19 3a.75.75 0 0 1-1.06 0l-3.19-3a.75.75 0 0 1 1.06-1.08l4 3z"
        )
    ).build()
    val play = ImageVector.Builder(
        name = "SF Symbols.Play", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M8 5v14l11-7z"
        )
    ).build()
    val pause = ImageVector.Builder(
        name = "SF Symbols.Pause", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M6 19h2V5H6zm8-14h2v14h-2z"
        )
    ).build()
    val forward = ImageVector.Builder(
        name = "SF Symbols.Forward", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M4.82 10.19a.75.75 0 0 1 0-1.38l3.19-3a.75.75 0 0 1 1.06 0l3.19 3a.75.75 0 1 1-1.06 1.08l-4-3a.75.75 0 0 1-1.06-1.08z"
        )
    ).build()
    val repeat = ImageVector.Builder(
        name = "SF Symbols.Repeat", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M17 1c-3.9 0-7 3.1-7 7s3.1 7 7 7-7-3.1-7-7v-1c4.4 0 8 3.6 8 8s-3.6 8-8 8-8-3.6-8-8v-1c4.4 0 8 3.6 8 8s-3.6 8-8 8-8-3.6-8-8z"
        )
    ).build()
    val more = ImageVector.Builder(
        name = "SF Symbols.More", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 10c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0-6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"
        )
    ).build()
    val quote = ImageVector.Builder(
        name = "SF Symbols.TextQuote", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M13 3c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 16c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"
        )
    ).build()
    val queue = ImageVector.Builder(
        name = "SF Symbols.Queue", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M3 18h6v-2H3zm0-4h12v-2H3zm4-8c0-1.1-.9-2-2-2H1c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h4c1.1 0 2-.9 2-2v-4h6v4c0 1.1.9 2 2 2h2c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2z"
        )
    ).build()
    val search = ImageVector.Builder(
        name = "SF Symbols.Search", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M15.5 14h-.79l-.28-.27A6.471 6.471 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C8.01 14 6 11.99 6 9.5S8.01 5 10.5 5 15 7.01 15 9.5 13.01 14 10.5 14z"
        )
    ).build()
    val home = ImageVector.Builder(
        name = "SF Symbols.Home", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M10 20v-6h4v6h5v-8h3L12 3z"
        )
    ).build()
    val settings = ImageVector.Builder(
        name = "SF Symbols.Settings", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M19.14 12.94c.04-.33.07-.66.07-1.04 0-2.19-1.49-4.03-3.57-4.41l-.69-.08c-.21-.1-.45-.17-.69-.17s-.48.07-.69.17l-.69.08c-2.09.38-3.57 2.22-3.57 4.41 0 .38.03.71.07 1.04-.15.25-.26.54-.26.86 0 .57.21 1.07.57 1.46 0 1.58.73 2.94 1.92 3.81l-.55 1c-.99-.53-1.59-1.6-1.59-2.73 0-.24.01-.47.03-.71l-2-.02v-1.5c0-.37.1-.72.26-.99l2.23-1c.12-.06.22-.15.31-.21-.16-.11-.28-.24-.37-.41-.16-.29-.25-.61-.25-.94 0-.56.18-1.06.49-1.44l1.84-.82c-.42-.92-.65-1.95-.65-3.03 0-2.44 1.98-4.43 4.42-4.43 1.23 0 2.35.5 3.17 1.36l1.43-1.08c-1.2-.86-2.64-1.36-4.08-1.36-2.74 0-5 2.25-5 5s2.26 5 5.01 5c2.61 0 4.77-2.05 4.96-4.66l2.14.91c-.32 1.54-1.49 2.74-3.04 2.74-1.23 0-2.36-.51-3.17-1.37l1.42 1.09c1.18.88 2.49 1.34 3.77 1.34 2.74 0 5-2.25 5-5s-2.25-5-4.99-5z"
        )
    ).build()
    val favorite = ImageVector.Builder(
        name = "SF Symbols.Favorite", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"
        )
    ).build()
    val star = ImageVector.Builder(
        name = "SF Symbols.Star", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"
        )
    ).build()
    val person = ImageVector.Builder(
        name = "SF Symbols.Person", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0-2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z"
        )
    ).build()
    val mic = ImageVector.Builder(
        name = "SF Symbols.Mic", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3z"
        )
    ).build()
    val radio = ImageVector.Builder(
        name = "SF Symbols.Radio", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z"
        )
    ).build()
    val cloud = ImageVector.Builder(
        name = "SF Symbols.Cloud", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M19.35 10.04C18.67 6.59 15.64 4 12 4 9.11 4 6.6 5.64 5.35 8.04 5.03 10.56 6 12.94 6.95 15H17v2h4v-2h.5c1.02 0 1.97-.49 2.5-1.32 1.41-2.16 3.3-3.56 4.33-5.06z"
        )
    ).build()
    val clock = ImageVector.Builder(
        name = "SF Symbols.Clock", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12.5 7H11v6l5.25 3.16.75-1.23-3.99-2.36z"
        )
    ).build()
    val warning = ImageVector.Builder(
        name = "SF Symbols.Warning", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M1 21h22L12 2z"
        )
    ).build()
    val menu = ImageVector.Builder(
        name = "SF Symbols.Menu", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z"
        )
    ).build()
    val delete = ImageVector.Builder(
        name = "SF Symbols.Delete", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"
        )
    ).build()
    val edit = ImageVector.Builder(
        name = "SF Symbols.Edit", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25z"
        )
    ).build()
    val share = ImageVector.Builder(
        name = "SF Symbols.Share", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M18 16.08c-.76 0-1.44.3-1.96.77.65-.1 1.4-.25 2.22-.25 2 0 4 1.8 4 4s-2 4-4 4-4-1.8-4-4 0-2.8 1.6-3.8 1.5-1.9 4.1-1.9 6 0-1.1-.2-2.1-.6-3 0-1.1-.2-2.1-.6-3"
        )
    ).build()
    val add_circle = ImageVector.Builder(
        name = "SF Symbols.AddCircle", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M13 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 5h3v3h2v-3h3v-2h-3V7h-2v3H12v-2z"
        )
    ).build()
    val check_circle = ImageVector.Builder(
        name = "SF Symbols.CheckCircle", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 15.84L9.09 16.36 6.5 18.54l4.5 4.5 7.5-7.5-1.42-1.41L12 14.34z"
        )
    ).build()
    val close_circle = ImageVector.Builder(
        name = "SF Symbols.CloseCircle", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1.22 18.22L6.05 14.94l1.41-1.41L11.17 12l-1.41-1.41L10.07 10.56 12 9.04l1.93 1.46 1.41-1.41L13.93 12l1.41 1.41L12.79 13.54 14.22 15z"
        )
    ).build()
    val info = ImageVector.Builder(
        name = "SF Symbols.Info", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v6z"
        )
    ).build()

    fun resolve(systemName: String): ImageVector? = when (systemName) {
        "shuffle", "shuffle.fill" -> shuffle
        "backward.fill", "chevron.backward", "arrow.turn.up.left" -> backward
        "play.fill", "play" -> play
        "pause.fill", "pause" -> pause
        "forward.fill", "chevron.forward", "arrow.forward" -> forward
        "repeat" -> repeat
        "more", "ellipsis", "ellipsis.circle", "line.horizontal.3", "list.bullet" -> more
        "text.quote", "quote.bubble" -> quote
        "music.note.list", "list.music.note", "music.note", "waveform" -> queue
        "magnifyingglass" -> search
        "house", "house.fill" -> home
        "gear", "gearshape.fill" -> settings
        "heart", "heart.fill" -> favorite
        "star", "star.fill" -> star
        "person", "person.fill" -> person
        "mic", "mic.fill" -> mic
        "radio", "radio.fill" -> radio
        "cloud", "cloud.fill" -> cloud
        "clock", "clock.fill" -> clock
        "exclamationmark", "exclamationmark.circle" -> warning
        "trash", "trash.fill" -> delete
        "rectangle.and.pencil", "square.and.pencil" -> edit
        "square.and.arrow.up" -> share
        "plus.circle", "plus.circle.fill" -> add_circle
        "checkmark.circle", "checkmark.circle.fill" -> check_circle
        "xmark.circle", "xmark.circle.fill" -> close_circle
        "info.circle", "info.circle.fill" -> info
        else -> null
    }
}
