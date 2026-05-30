package com.example.cinetv.domain.model

data class MovieDetail(
    val id: Int,
    val title: String,
    val tagline: String,
    val overview: String,
    val posterUrl: String,
    val backdropUrl: String,
    val rating: Double,
    val releaseYear: String,
    val runtime: String,
    val genres: List<String>,
    val imdbId: String?,
    /** Full play URL: https://www.playimdb.com/title/{imdbId}/ */
    val playUrl: String,
    val cast: List<CastMember>,
    val similarMovies: List<Movie>
)

data class CastMember(
    val id: Int,
    val name: String,
    val character: String,
    val profileUrl: String?
)
