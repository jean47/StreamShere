package com.streamshere.app.ui

import java.util.Locale

fun compactCount(value: Int): String {
    return when {
        value >= 1_000_000 -> String.format(Locale.FRANCE, "%.1f M", value / 1_000_000f)
        value >= 1_000 -> String.format(Locale.FRANCE, "%.1f k", value / 1_000f)
        else -> value.toString()
    }
}
