package com.tvk.moviebrowser.data

data class Movie(
    val id: Int,
    val title: String,
    val overview: String?,
    val poster_path: String?,
    val release_date: String?
)

data class SearchResponse(
    val results: List<Movie>
)

data class MovieDetails(
    val id: Int,
    val title: String,
    val imdb_id: String?
)
