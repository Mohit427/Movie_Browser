package com.tvk.moviebrowser

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.leanback.app.SearchSupportFragment
import androidx.leanback.widget.*
import com.tvk.moviebrowser.data.Movie
import com.tvk.moviebrowser.data.TmdbService
import com.tvk.moviebrowser.ui.MoviePresenter
import kotlinx.coroutines.*

class SearchFragment : SearchSupportFragment(), SearchSupportFragment.SearchResultProvider {

    private val rowsAdapter = ArrayObjectAdapter(ListRowPresenter())
    private val movieAdapter = ArrayObjectAdapter(MoviePresenter())
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setSearchResultProvider(this)
        rowsAdapter.add(ListRow(HeaderItem("Results"), movieAdapter))
        setOnItemViewClickedListener { _, item, _, _ ->
            (item as? Movie)?.let { openMovie(it) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.requestFocus()
    }

    override fun getResultsAdapter(): ObjectAdapter = rowsAdapter

    override fun onQueryTextChange(query: String): Boolean {
        searchJob?.cancel()
        if (query.length >= 2) {
            searchJob = scope.launch {
                delay(300)
                runSearch(query)
            }
        }
        return true
    }

    override fun onQueryTextSubmit(query: String): Boolean {
        searchJob?.cancel()
        if (query.isNotEmpty()) scope.launch { runSearch(query) }
        return true
    }

    private suspend fun runSearch(query: String) {
        try {
            val results = TmdbService.api.searchMovies(BuildConfig.TMDB_API_KEY, query)
            movieAdapter.clear()
            movieAdapter.addAll(0, results.results)
        } catch (e: Exception) {
            // network error — results stay empty
        }
    }

    private fun openMovie(movie: Movie) {
        scope.launch {
            try {
                val details = TmdbService.api.getMovieDetails(movie.id, BuildConfig.TMDB_API_KEY)
                val imdbId = details.imdb_id ?: return@launch
                val url = "https://www.playimdb.com/title/$imdbId/"
                startActivity(Intent(requireContext(), WebViewActivity::class.java).apply {
                    putExtra(WebViewActivity.EXTRA_URL, url)
                })
            } catch (e: Exception) {
                // network error — do nothing
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
