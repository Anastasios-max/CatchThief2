package com.wezdragon.catchthief

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

// Μοντέλο αρχείου πειστηρίου
data class EvidenceMediaItem(
    val file: File,
    val isVideo: Boolean
)

// Μοντέλο συμβάντος διάρρηξης
data class IncidentRecord(
    val id: String,
    val timestampText: String,
    val locationText: String,
    val triggerReason: String,
    val mediaList: List<EvidenceMediaItem>
)

// Adapter για τα Thumbnails των εικόνων/βίντεο
class MediaThumbnailAdapter(
    private val items: List<EvidenceMediaItem>,
    private val onMediaClick: (EvidenceMediaItem) -> Unit
) : RecyclerView.Adapter<MediaThumbnailAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivThumbnail: ImageView = view.findViewById(R.id.ivThumbnail)
        val ivPlayBadge: ImageView = view.findViewById(R.id.ivPlayBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_evidence_thumbnail, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        if (item.isVideo) {
            holder.ivPlayBadge.visibility = View.VISIBLE
            val thumb: Bitmap? = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ThumbnailUtils.createVideoThumbnail(item.file, Size(200, 200), null)
                } else {
                    @Suppress("DEPRECATION")
                    ThumbnailUtils.createVideoThumbnail(item.file.absolutePath, MediaStore.Images.Thumbnails.MINI_KIND)
                }
            } catch (e: Exception) {
                null
            }

            if (thumb != null) {
                holder.ivThumbnail.setImageBitmap(thumb)
            } else {
                holder.ivThumbnail.setImageResource(android.R.drawable.ic_media_play)
            }
        } else {
            holder.ivPlayBadge.visibility = View.GONE
            val bmp = BitmapFactory.decodeFile(item.file.absolutePath)
            if (bmp != null) {
                holder.ivThumbnail.setImageBitmap(bmp)
            } else {
                holder.ivThumbnail.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        }

        holder.itemView.setOnClickListener {
            onMediaClick(item)
        }
    }

    override fun getItemCount(): Int = items.size
}

// Adapter για τις Κάρτες Συμβάντων
class IncidentAdapter(
    private val incidentList: List<IncidentRecord>,
    private var columnsCount: Int,
    private val onMediaClick: (EvidenceMediaItem) -> Unit
) : RecyclerView.Adapter<IncidentAdapter.ViewHolder>() {

    fun updateColumns(newColumns: Int) {
        this.columnsCount = newColumns
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvIncidentDate: TextView = view.findViewById(R.id.tvIncidentDate)
        val tvIncidentLocation: TextView = view.findViewById(R.id.tvIncidentLocation)
        val tvIncidentBadge: TextView = view.findViewById(R.id.tvIncidentBadge)
        val rvMediaGrid: RecyclerView = view.findViewById(R.id.rvMediaGrid)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_evidence_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val incident = incidentList[position]

        holder.tvIncidentDate.text = incident.timestampText
        holder.tvIncidentLocation.text = incident.locationText
        holder.tvIncidentBadge.text = incident.triggerReason

        holder.rvMediaGrid.layoutManager = GridLayoutManager(holder.itemView.context, columnsCount)
        holder.rvMediaGrid.adapter = MediaThumbnailAdapter(incident.mediaList, onMediaClick)
    }

    override fun getItemCount(): Int = incidentList.size
}
