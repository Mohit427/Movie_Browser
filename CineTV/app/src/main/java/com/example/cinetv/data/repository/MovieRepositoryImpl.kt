package com.example.cinetv.data.repository

import com.example.cinetv.data.api.TmdbApiService
import com.example.cinetv.data.api.dto.MovieDto
import com.example.cinetv.domain.model.CastMember
import com.example.cinetv.domain.model.Movie
import com.example.cinetv.domain.model.MovieDetail
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRepositoryImpl @Inject constructor(
    private val api: TmdbApiService
) : MovieRepository {

    companion object {
        private const val IMAGE_W500   = "https://image.tmdb.org/t/p/w500"
        private const val IMAGE_W1280  = "https://image.tmdb.org/t/p/w1280"
        // vidsrc.to supports WebView embedding via IMDB ID — no X-Frame-Options block
        private const val PLAY_BASE    = "https://vidsrc.to/embed/movie/"
    }

    override suspend fun getTrendingMovies(): Result<List<Movie>> = runCatching {
        api.getTrendingMovies().results.map { it.toMovie() }
    }

    override suspend fun getPopularMovies(): Result<List<Movie>> = runCatching {
        api.getPopularMovies().results.map { it.toMovie() }
    }

    override suspend fun getTopRatedMovies(): Result<List<Movie>> = runCatching {
        api.getTopRatedMovies().results.map { it.toMovie() }
    }

    override suspend fun getUpcomingMovies(): Result<List<Movie>> = runCatching {
        api.getUpcomingMovies().results.map { it.toMovie() }
    }

    override suspend fun searchMovies(query: String): Result<List<Movie>> = runCatching {
        api.searchMovies(query).results.map { it.toMovie() }
    }

    override suspend fun getMovieDetail(id: Int): Result<MovieDetail> = runCatching {
        val detail  = api.getMovieDetail(id)
        val credits = runCatching { api.getMovieCredits(id) }.getOrNull()
        val similar = runCatching { api.getSimilarMovies(id) }.getOrNull()

        val imdbId  = detail.imdbId
        // Build play URL: https://www.playimdb.com/title/tt1234567/
        val playUrl = if (!imdbId.isNullOrEmpty()) "$PLAY_BASE$imdbId" else ""

        MovieDetail(
            id           = detail.id,
            title        = detail.title,
            tagline      = detail.tagline.orEmpty(),
            overview     = detail.overview,
            posterUrl    = detail.posterPath?.let { "$IMAGE_W500$it" }.orEmpty(),
            backdropUrl  = detail.backdropPath?.let { "$IMAGE_W1280$it" }.orEmpty(),
            rating       = detail.voteAverage,
            releaseYear  = detail.releaseDate?.take(4).orEmpty(),
            runtime      = detail.runtime?.let { "${it / 60}h ${it % 60}m" } ?: "N/A",
            genres       = detail.genres.map { it.name },
            imdbId       = imdbId,
            playUrl      = playUrl,
            cast         = credits?.cast?.take(12)?.map { cast ->
                CastMember(
                    id         = cast.id,
                    name       = cast.name,
                    character  = cast.character,
                    profileUrl = cast.profilePath?.let { "$IMAGE_W500$it" }
                )
            }.orEmpty(),
            similarMovies = similar?.results?.take(12)?.map { it.toMovie() }.orEmpty()
        )
    }

    private fun MovieDto.toMovie() = Movie(
        id          = id,
        title       = title,
        overview    = overview,
        posterUrl   = posterPath?.let { "$IMAGE_W500$it" }.orEmpty(),
        backdropUrl = backdropPath?.let { "$IMAGE_W1280$it" }.orEmpty(),
        rating      = voteAverage,
        releaseYear = releaseDate?.take(4).orEmpty()
    )
}
