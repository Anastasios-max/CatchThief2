package com.wezdragon.catchthief

import android.content.Context
import android.content.Intent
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
        // Εντοπισμός του σωστού layout για το item (item_evidence ή item_incident)
        val context = parent.context
        var layoutId = context.resources.getIdentifier("item_evidence", "layout", context.packageName)
        if (layoutId == 0) {
            layoutId = context.resources.getIdentifier("item_incident", "layout", context.packageName)
        }
        if (layoutId == 0) {
            layoutId = context.resources.getIdentifier("item_evidence_card", "layout", context.packageName)
        }

        val view = LayoutInflater.from(context).inflate(layoutId, parent, false)
        return EvidenceViewHolder(view)
    }

    override fun onBindViewHolder(holder: EvidenceViewHolder, position: Int) {
        val record = incidentList[position]
        holder.bind(record, columnsCount, onDeleteClick)
    }

    override fun getItemCount(): Int = incidentList.size

    class EvidenceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val context: Context = itemView.context

        private fun findViewByName(idName: String): View? {
            val resId = context.resources.getIdentifier(idName, "id", context.packageName)
            return if (resId != 0) itemView.findViewById(resId) else null
        }

        // Ασφαλής εύρεση Views ανεξάρτητα από το όνομα που δόθηκε στο XML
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
                    ivThumbnail?.setColorFilter(Color.parseColor("#4000D2FF"))
                } else {
                    ivThumbnail?.clearColorFilter()
                    try {
                        val bitmap = BitmapFactory.decodeFile(firstMedia.file.absolutePath)
                        ivThumbnail?.setImageBitmap(bitmap)
                    } catch (_: Exception) {}
                }

                // Κλικ για προβολή αρχείου (Real-time View)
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
            } catch (e: Exception) {
                Toast.makeText(context, "Αδυναμία προβολής αρχείου", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
