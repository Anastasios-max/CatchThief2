package com.wezdragon.catchthief

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EvidenceFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEvidenceCount: TextView
    private lateinit var tvEmptyState: TextView
    private lateinit var btnClearEvidence: Button

    private val evidenceFiles = mutableListOf<File>()
    private lateinit var fileAdapter: CyberEvidenceAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_evidence, container, false)
        recyclerView = view.findViewById(R.id.rvEvidenceList)
        tvEvidenceCount = view.findViewById(R.id.tvEvidenceCount)
        tvEmptyState = view.findViewById(R.id.tvEmptyState)
        btnClearEvidence = view.findViewById(R.id.btnClearEvidence)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        fileAdapter = CyberEvidenceAdapter(evidenceFiles, { file ->
            openFile(file)
        }, { file ->
            confirmDeleteFile(file)
        })
        recyclerView.adapter = fileAdapter

        btnClearEvidence.setOnClickListener {
            if (evidenceFiles.isEmpty()) {
                Toast.makeText(requireContext(), "Ο φάκελος πειστηρίων είναι ήδη άδειος", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            confirmClearAll()
        }

        loadEvidenceFiles()
    }

    override fun onResume() {
        super.onResume()
        loadEvidenceFiles()
    }

    private fun loadEvidenceFiles() {
        evidenceFiles.clear()
        
        // Φάκελος όπου αποθηκεύει το EvidenceCaptureEngine
        val evidenceDir = File(requireContext().filesDir, "evidence")
        if (evidenceDir.exists()) {
            val files = evidenceDir.listFiles()?.filter { it.isFile && it.length() > 0 }
            if (files != null) {
                evidenceFiles.addAll(files)
            }
        }

        evidenceFiles.sortByDescending { it.lastModified() }

        tvEvidenceCount.text = "${evidenceFiles.size} αρχεία καταγεγραμμένα"
        tvEmptyState.visibility = if (evidenceFiles.isEmpty()) View.VISIBLE else View.GONE
        recyclerView.visibility = if (evidenceFiles.isEmpty()) View.GONE else View.VISIBLE

        if (::fileAdapter.isInitialized) {
            fileAdapter.notifyDataSetChanged()
        }
    }

    private fun openFile(file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(file))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Δεν βρέθηκε κατάλληλη εφαρμογή προβολής", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmDeleteFile(file: File) {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Διαγραφή Πειστηρίου")
            .setMessage("Θέλετε να διαγραφεί το αρχείο ${file.name};")
            .setPositiveButton("Διαγραφή") { _, _ ->
                if (file.delete()) {
                    loadEvidenceFiles()
                    Toast.makeText(requireContext(), "Το αρχείο διαγράφηκε", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Άκυρο", null)
            .show()
    }

    private fun confirmClearAll() {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Εκκαθάριση Όλων")
            .setMessage("Θα διαγραφούν οριστικά όλα τα καταγεγραμμένα πειστήρια. Συνέχεια;")
            .setPositiveButton("Εκκαθάριση") { _, _ ->
                val evidenceDir = File(requireContext().filesDir, "evidence")
                evidenceDir.listFiles()?.forEach { it.delete() }
                loadEvidenceFiles()
                Toast.makeText(requireContext(), "Όλα τα πειστήρια διαγράφηκαν", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Άκυρο", null)
            .show()
    }

    private fun getMimeType(file: File): String {
        val name = file.name.lowercase(Locale.ROOT)
        return when {
            name.endsWith(".mp4") -> "video/mp4"
            name.endsWith(".m4a") -> "audio/mp4"
            name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") -> "image/jpeg"
            else -> "*/*"
        }
    }

    class CyberEvidenceAdapter(
        private val files: List<File>,
        private val onItemClick: (File) -> Unit,
        private val onItemLongClick: (File) -> Unit
    ) : RecyclerView.Adapter<CyberEvidenceAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(android.R.id.text1)
            val tvDetails: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            view.setBackgroundColor(Color.parseColor("#13273D"))
            view.findViewById<TextView>(android.R.id.text1).setTextColor(Color.parseColor("#00D2FF"))
            view.findViewById<TextView>(android.R.id.text2).setTextColor(Color.parseColor("#90A4AE"))
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val file = files[position]
            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date(file.lastModified()))
            val sizeKb = file.length() / 1024

            val name = file.name.lowercase(Locale.ROOT)
            val icon = when {
                name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") -> "📸"
                name.endsWith(".mp4") -> "🎥"
                name.startsWith("audio_") || name.endsWith(".m4a") -> "🎙️"
                else -> "📁"
            }

            holder.tvName.text = "$icon ${file.name}"
            holder.tvDetails.text = "$dateStr • $sizeKb KB"

            holder.itemView.setOnClickListener { onItemClick(file) }
            holder.itemView.setOnLongClickListener {
                onItemLongClick(file)
                true
            }
        }

        override fun getItemCount() = files.size
    }
}
