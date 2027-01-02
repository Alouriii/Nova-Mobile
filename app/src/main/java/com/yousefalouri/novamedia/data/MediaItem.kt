package com.yousefalouri.novamedia.data

enum class MediaKind { MOVIE, SERIES }

data class MediaItem(
    val id: String,
    val title: String,
    val year: Int,
    val kind: MediaKind,
    val genre: String,
    val summary: String,
    val rating: String,
    val duration: String,
    val art: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val providerId: Int? = null,
    val isDemo: Boolean = true,
)

val demoCatalog = listOf(
    MediaItem("orbit", "The Silent Orbit", 2024, MediaKind.MOVIE, "Sci-Fi", "A lone cartographer finds a signal hidden in the quiet edge of space.", "8.4", "2h 08m", "◉"),
    MediaItem("blue-hour", "Blue Hour", 2023, MediaKind.MOVIE, "Drama", "Two strangers share one night in a city that never quite sleeps.", "7.9", "1h 52m", "◌"),
    MediaItem("northline", "Northline", 2025, MediaKind.SERIES, "Mystery", "A small coastal town begins receiving tomorrow's weather reports.", "8.7", "2 seasons", "⌁"),
    MediaItem("afterlight", "Afterlight", 2024, MediaKind.SERIES, "Adventure", "A family restores an old observatory and discovers its unfinished story.", "8.1", "1 season", "✦"),
    MediaItem("wild-tide", "Wild Tide", 2022, MediaKind.MOVIE, "Adventure", "A marine biologist returns home to protect a changing shoreline.", "7.6", "1h 46m", "≈"),
    MediaItem("glass-garden", "Glass Garden", 2025, MediaKind.MOVIE, "Thriller", "A botanist's new greenhouse has one room that was never on the plans.", "8.0", "1h 58m", "❋"),
)
