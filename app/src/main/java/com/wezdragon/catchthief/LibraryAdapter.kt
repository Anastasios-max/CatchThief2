package com.wezdragon.catchthief

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView

class LibraryAdapter(
    private val items: List<LibraryItem>,
    private val onItemClick: ((LibraryItem) -> Unit)? = null
) : RecyclerView.Adapter<LibraryAdapter.LibraryViewHolder>() {

    class LibraryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvLibraryName)
        val tvAuthor: TextView = view.findViewById(R.id.tvLibraryAuthor)
        val tvWebsite: TextView = view.findViewById(R.id.tvLibraryWebsite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LibraryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_library, parent, false)
        return LibraryViewHolder(view)
    }

    override fun onBindViewHolder(holder: LibraryViewHolder, position: Int) {
        val item = items[position]
        holder.tvName.text = item.name
        holder.tvAuthor.text = item.author
        holder.tvWebsite.text = item.url

        holder.itemView.setOnClickListener {
            if (onItemClick != null) {
                onItemClick.invoke(item)
            } else {
                openUrl(holder.itemView, item.url)
            }
        }

        holder.tvWebsite.setOnClickListener {
            openUrl(holder.itemView, item.url)
        }
    }

    private fun openUrl(view: View, url: String) {
        if (url.isBlank()) return
        val context = view.context
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }

    override fun getItemCount(): Int = items.size
}