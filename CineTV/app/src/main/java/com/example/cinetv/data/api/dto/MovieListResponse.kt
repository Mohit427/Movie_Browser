package com.example.cinetv.data.api.dto

import com.google.gson.annotations.SerializedName

data class MovieListResponse(
    @SerializedName("results")       val results: List<MovieDto> = emptyList(),
    @SerializedName("total_results") val totalResults: Int = 0,
    @SerializedName("total_pages")   val totalPages: Int = 1
)

data class MovieDto(
    @SerializedName("id")            val id: Int,
    @SerializedName("title")         val title: String,
    @SerializedName("overview")      val overview: String,
    @SerializedName("poster_path")   val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("vote_average")  val voteAverage: Double,
    @SerializedName("release_date")  val releaseDate: String?,
    @SerializedName("genre_ids")     val genreIds: List<Int> = emptyList()
)
