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
        val context = holder.itemView.context

        // Ώρα και Τοποθεσία
        holder.tvTimestamp.text = item.timestamp
        holder.tvLocation.text = item.location

        // Τύπος συμβάντος με δυναμική μετάφραση
        holder.tvEventTypeBadge.text = when (item.eventType.name) {
            "FAILED_ATTEMPT" -> context.getString(R.string.title_failed_attempts)
            "BREAK_IN" -> context.getString(R.string.title_break_in)
            "FAKE_HOME" -> context.getString(R.string.title_fake_home)
            "SIM_CHANGE" -> context.getString(R.string.title_sim_alert)
            else -> item.eventType.displayName
        }

        // Εμφάνιση κουμπιού αναπαραγωγής εγγραφής video/audio
        if (item.hasVideoAudio) {
            holder.ivPlayVideoAudio.visibility = View.VISIBLE
            holder.ivPlayVideoAudio.setOnClickListener {
                // Ενέργεια αναπαραγωγής βίντεο / ήχου
            }
        } else {
            holder.ivPlayVideoAudio.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = logs.size

    fun updateData(newLogs: List<LogEntry>) {
        this.logs = newLogs
        notifyDataSetChanged()
    }
}
