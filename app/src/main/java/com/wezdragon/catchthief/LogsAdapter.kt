package com.wezdragon.catchthief

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class LogsAdapter(private var logs: List<LogEntry>) :
    RecyclerView.Adapter<LogsAdapter.LogViewHolder>() {

    class LogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTimestamp: TextView = itemView.findViewById(R.id.tvLogTimestamp)
        val tvLocation: TextView = itemView.findViewById(R.id.tvLogLocation)
        val tvEventTypeBadge: TextView = itemView.findViewById(R.id.tvEventTypeBadge)
        val ivPlayVideoAudio: ImageView = itemView.findViewById(R.id.ivPlayVideoAudio)
        val rvThumbnails: RecyclerView = itemView.findViewById(R.id.rvThumbnails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_log_card, parent, false)
        return LogViewHolder(view)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        val item = logs[position]

        // Ώρα και Τοποθεσία
        holder.tvTimestamp.text = item.timestamp
        holder.tvLocation.text = item.location

        // Τύπος συμβάντος (Διάρρηξη, Αποτυχία ξεκλειδώματος, Ψεύτικη αρχική οθόνη)
        holder.tvEventTypeBadge.text = item.eventType.displayName

        // Εμφάνιση κυκλικού Cyan κουμπιού αναπαραγωγής αν υπάρχει εγγραφή video/audio
        if (item.hasVideoAudio) {
            holder.ivPlayVideoAudio.visibility = View.VISIBLE
            holder.ivPlayVideoAudio.setOnClickListener {
                // Ενέργεια αναπαραγωγής βίντεο / ήχου
            }
        } else {
            holder.ivPlayVideoAudio.visibility = View.GONE
        }

        // Εδώ αργότερα συνδέουμε τον εσωτερικό adapter για τα thumbnails εικόνων
    }

    override fun getItemCount(): Int = logs.size

    // Συνάρτηση για ανανέωση της λίστας
    fun updateData(newLogs: List<LogEntry>) {
        this.logs = newLogs
        notifyDataSetChanged()
    }
}