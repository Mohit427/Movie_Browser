package com.tvk.moviebrowser.ui

import android.animation.ObjectAnimator
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.leanback.widget.Presenter
import com.tvk.moviebrowser.data.Movie

/**
 * Presents a single [Movie] as a two-line text card inside the Leanback
 * search results grid.
 *
 * Focus behaviour:
 *  - Focused   → background becomes indigo (#5C6BC0), card scales up to 1.1×
 *  - Unfocused → background transparent, scale returns to 1.0×
 *
 * Animations use [ViewPropertyAnimator] (no extra library) at 150 ms duration.
 */
class MoviePresenter : Presenter() {

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)

        view.isFocusable = true
        view.isFocusableInTouchMode = false          // D-pad only, not touch
        view.isClickable = true

        view.setOnFocusChangeListener { v, hasFocus ->
            val targetScale = if (hasFocus) 1.1f else 1.0f
            val targetBg    = if (hasFocus) Color.parseColor("#5C6BC0") else Color.TRANSPARENT

            // Scale animation — elevates the focused card above its neighbours
            v.animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(150)
                .start()

            // Colour fade via an ObjectAnimator on alpha (simple, no ArgbEvaluator)
            // We apply the colour directly; the subtle scale already signals focus clearly.
            v.setBackgroundColor(targetBg)

            // Raise the focused view so it draws above adjacent cards
            v.translationZ = if (hasFocus) 8f else 0f
        }

        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val movie = item as Movie
        viewHolder.view.apply {
            findViewById<TextView>(android.R.id.text1).apply {
                text = movie.title
                setTextColor(Color.WHITE)
            }
            findViewById<TextView>(android.R.id.text2).apply {
                text = movie.release_date?.take(4) ?: ""
                setTextColor(Color.parseColor("#B0BEC5"))
            }
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        // Reset scale/state so recycled views don't show stale focus styling
        viewHolder.view.apply {
            scaleX = 1.0f
            scaleY = 1.0f
            translationZ = 0f
            setBackgroundColor(Color.TRANSPARENT)
        }
    }
}
