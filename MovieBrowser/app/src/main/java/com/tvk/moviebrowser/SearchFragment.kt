package com.tvk.moviebrowser

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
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
        // Request focus so D-pad is captured by the Leanback search bar immediately.
        view.requestFocus()
    }

    // ── SearchResultProvider ──────────────────────────────────────────────────

    override fun getResultsAdapter(): ObjectAdapter = rowsAdapter

    override fun onQueryTextChange(query: String): Boolean {
        searchJob?.cancel()
        if (query.length >= 2) {
            searchJob = scope.launch {
                delay(300)          // debounce: wait for the user to stop typing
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

    // ── Network calls ─────────────────────────────────────────────────────────

    /**
     * Search TMDB for [query]. Shows a toast on timeout (> 10 s) or any
     * network failure so the user knows something went wrong.
     */
    private suspend fun runSearch(query: String) {
        try {
            withTimeout(10_000L) {
                val results = TmdbService.api.searchMovies(BuildConfig.TMDB_API_KEY, query)
                movieAdapter.clear()
                movieAdapter.addAll(0, results.results)
            }
        } catch (e: TimeoutCancellationException) {
            showToast(getString(R.string.error_network))
        } catch (e: Exception) {
            // Swallow other errors silently — results list stays empty
        }
    }

    /**
     * Fetch the IMDb ID for [movie] then launch the player.
     * Shows a "Stream Unavailable" dialog if TMDB has no IMDb ID, times out,
     * or returns any error.
     */
    private fun openMovie(movie: Movie) {
        scope.launch {
            try {
                withTimeout(8_000L) {
                    val details = TmdbService.api.getMovieDetails(movie.id, BuildConfig.TMDB_API_KEY)
                    val imdbId = details.imdb_id
                    if (imdbId.isNullOrBlank()) {
                        showStreamUnavailableDialog()
                        return@withTimeout
                    }
                    val url = "https://www.playimdb.com/title/$imdbId/"
                    startActivity(Intent(requireContext(), WebViewActivity::class.java).apply {
                        putExtra(WebViewActivity.EXTRA_URL, url)
                    })
                }
            } catch (e: TimeoutCancellationException) {
                showStreamUnavailableDialog()
            } catch (e: Exception) {
                showStreamUnavailableDialog()
            }
        }
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    private fun showToast(msg: String) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
    }

    /**
     * Modal dialog informing the user that no stream was found.
     * Dismissing the dialog returns focus to the search bar automatically
     * because [SearchSupportFragment] holds focus when no dialog is on screen.
     */
    private fun showStreamUnavailableDialog() {
        if (!isAdded) return
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.error_stream_unavailable)
            .setMessage(R.string.error_stream_unavailable_msg)
            .setPositiveButton(R.string.btn_ok) { dialog, _ ->
                dialog.dismiss()
                // Restore focus to the search row
                view?.requestFocus()
            }
            .show()
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
