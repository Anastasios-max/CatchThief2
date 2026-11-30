package com.wezdragon.catchthief

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import kotlin.math.max

class EvidenceAdapter(
    private var incidentList: MutableList<IncidentRecord>,
    private var columnsCount: Int,
    private val onDeleteClick: (IncidentRecord) -> Unit
) : RecyclerView.Adapter<EvidenceAdapter.EvidenceViewHolder>() {

    fun updateData(newList: List<IncidentRecord>) {
        incidentList.clear()
        incidentList.addAll(newList)
        notifyDataSetChanged()
    }

    fun updateColumns(columns: Int) {
        columnsCount = columns
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EvidenceViewHolder {
        val context = parent.context
        val layoutId = resolveLayoutId(context)
        val view = LayoutInflater.from(context).inflate(layoutId, parent, false)
        return EvidenceViewHolder(view)
    }

    override fun onBindViewHolder(holder: EvidenceViewHolder, position: Int) {
        val record = incidentList[position]
        holder.bind(record, columnsCount, onDeleteClick)
    }

    override fun getItemCount(): Int = incidentList.size

    private fun resolveLayoutId(context: Context): Int {
        val candidates = listOf("item_evidence", "item_incident", "item_evidence_card")
        for (name in candidates) {
            val id = context.resources.getIdentifier(name, "layout", context.packageName)
            if (id != 0) return id
        }
        return R.layout.item_evidence
    }

    class EvidenceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val context: Context = itemView.context

        private fun findViewByName(idName: String): View? {
            val resId = context.resources.getIdentifier(idName, "id", context.packageName)
            return if (resId != 0) itemView.findViewById(resId) else null
        }

        private val ivThumbnail: ImageView? = (
            findViewByName("ivEvidenceThumbnail")
                ?: findViewByName("ivThumbnail")
                ?: findViewByName("ivImage")
                ?: findViewByName("imagePreview")
        ) as? ImageView

        private val tvTimestamp: TextView? = (
            findViewByName("tvEvidenceTimestamp")
                ?: findViewByName("tvTimestamp")
                ?: findViewByName("tvDate")
                ?: findViewByName("tvTime")
        ) as? TextView

        private val tvLocation: TextView? = (
            findViewByName("tvEvidenceLocation")
                ?: findViewByName("tvLocation")
                ?: findViewByName("tvAddress")
                ?: findViewByName("tvGps")
        ) as? TextView

        private val btnDelete: View? = (
            findViewByName("btnDeleteEvidence")
                ?: findViewByName("btnDelete")
                ?: findViewByName("ivDelete")
                ?: findViewByName("deleteIcon")
        )

        fun bind(
            record: IncidentRecord,
            columns: Int,
            onDeleteClick: (IncidentRecord) -> Unit
        ) {
            tvTimestamp?.text = record.timestampText
            tvLocation?.text = record.locationText

            val firstMedia = record.mediaList.firstOrNull()

            if (firstMedia != null && firstMedia.file.exists()) {
                if (firstMedia.isVideo) {
                    ivThumbnail?.setImageResource(android.R.drawable.presence_video_online)
                    ivThumbnail?.setColorFilter(Color.parseColor("#00D2FF"))
                } else {
                    ivThumbnail?.clearColorFilter()
                    val reqSize = if (columns >= 3) 240 else 360
                    val thumb = decodeSampledBitmap(firstMedia.file.absolutePath, reqSize, reqSize)
                    if (thumb != null) {
                        ivThumbnail?.setImageBitmap(thumb)
                    } else {
                        ivThumbnail?.setImageResource(android.R.drawable.ic_menu_camera)
                    }
                }

                itemView.setOnClickListener {
                    openMediaFile(firstMedia.file, firstMedia.isVideo)
                }
            } else {
                ivThumbnail?.setImageResource(android.R.drawable.ic_menu_camera)
                ivThumbnail?.setColorFilter(Color.parseColor("#757575"))
            }

            btnDelete?.setOnClickListener {
                onDeleteClick(record)
            }
        }

        private fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
            return try {
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(path, options)

                val height = options.outHeight
                val width = options.outWidth
                var inSampleSize = 1

                if (height > reqHeight || width > reqWidth) {
                    val halfHeight = height / 2
                    val halfWidth = width / 2
                    while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                        inSampleSize *= 2
                    }
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    this.inSampleSize = max(1, inSampleSize)
                }
                BitmapFactory.decodeFile(path, decodeOptions)
            } catch (_: Exception) {
                null
            }
        }

        private fun openMediaFile(file: File, isVideo: Boolean) {
            try {
                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, if (isVideo) "video/*" else "image/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(context, "Αδυναμία προβολής αρχείου", Toast.LENGTH_SHORT).show()
            }
        }
    }
}