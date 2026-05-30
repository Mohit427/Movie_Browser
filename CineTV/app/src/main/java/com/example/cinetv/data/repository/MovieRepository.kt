package com.example.cinetv.data.repository

import com.example.cinetv.domain.model.Movie
import com.example.cinetv.domain.model.MovieDetail

interface MovieRepository {
    suspend fun getTrendingMovies(): Result<List<Movie>>
    suspend fun getPopularMovies(): Result<List<Movie>>
    suspend fun getTopRatedMovies(): Result<List<Movie>>
    suspend fun getUpcomingMovies(): Result<List<Movie>>
    suspend fun searchMovies(query: String): Result<List<Movie>>
    suspend fun getMovieDetail(id: Int): Result<MovieDetail>
}
