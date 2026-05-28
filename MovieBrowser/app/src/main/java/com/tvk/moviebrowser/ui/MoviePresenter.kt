package com.tvk.moviebrowser.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.leanback.widget.Presenter
import com.tvk.moviebrowser.data.Movie

class MoviePresenter : Presenter() {

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        view.isFocusable = true
        view.isFocusableInTouchMode = true
        view.setOnFocusChangeListener { v, hasFocus ->
            v.setBackgroundColor(if (hasFocus) Color.parseColor("#3D5AFE") else Color.TRANSPARENT)
        }
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val movie = item as Movie
        viewHolder.view.findViewById<TextView>(android.R.id.text1).text = movie.title
        viewHolder.view.findViewById<TextView>(android.R.id.text2).text =
            movie.release_date?.take(4) ?: ""
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {}
}
