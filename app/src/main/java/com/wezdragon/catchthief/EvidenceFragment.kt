package com.wezdragon.catchthief

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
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

    private lateinit var prefs: SharedPreferences
    private lateinit var rvEvidenceList: RecyclerView
    private lateinit var layoutEmptyEvidence: View
    private lateinit var btnChangeGridColumns: ImageView
    private lateinit var btnShowAuditLogs: TextView
    private lateinit var tvCurrentColumnsBadge: TextView

    private lateinit var incidentAdapter: IncidentAdapter
    private val incidents = mutableListOf<IncidentRecord>()

    companion object {
        private const val PREFS_NAME = "CyberShieldSettings"
        private const val KEY_EVIDENCE_COLUMNS = "evidence_grid_columns"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_evidence, container, false)

        prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        rvEvidenceList = view.findViewById(R.id.rvEvidenceList)
        layoutEmptyEvidence = view.findViewById(R.id.layoutEmptyEvidence)
        btnChangeGridColumns = view.findViewById(R.id.btnChangeGridColumns)
        btnShowAuditLogs = view.findViewById(R.id.btnShowAuditLogs)
        tvCurrentColumnsBadge = view.findViewById(R.id.tvCurrentColumnsBadge)

        val savedColumns = prefs.getInt(KEY_EVIDENCE_COLUMNS, 3).coerceIn(1, 6)
        updateColumnsBadge(savedColumns)

        setupRecyclerView(savedColumns)
        loadEvidenceData()

        btnChangeGridColumns.setOnClickListener {
            showColumnsSelectionDialog()
        }

        btnShowAuditLogs.setOnClickListener {
            showAuditLogsDialog()
        }

        return view
    }

    private fun setupRecyclerView(initialColumns: Int) {
        incidentAdapter = IncidentAdapter(incidents, initialColumns) { mediaItem ->
            openMediaFile(mediaItem)
        }
        rvEvidenceList.layoutManager = LinearLayoutManager(requireContext())
        rvEvidenceList.adapter = incidentAdapter
    }

    // Φόρτωση αρχείων από τον εσωτερικό φάκελο capture της εφαρμογής
    private fun loadEvidenceData() {
        incidents.clear()
        val captureDir = File(requireContext().filesDir, "captures")
        
        // Διασφάλιση ότι υπάρχει ο φάκελος χωρίς σφάλματα
        if (!captureDir.exists()) {
            captureDir.mkdirs()
        }

        val allFiles = captureDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (allFiles.isNotEmpty()) {
            val mediaItems = allFiles.map { file ->
                EvidenceMediaItem(
                    file = file,
                    isVideo = file.extension.lowercase(Locale.ROOT) in listOf("mp4", "mkv", "3gp")
                )
            }

            val lastModified = SimpleDateFormat("dd/MM/yyyy, HH:mm", Locale.getDefault())
                .format(Date(allFiles.first().lastModified()))

            incidents.add(
                IncidentRecord(
                    id = "1",
                    timestampText = lastModified,
                    locationText = "Τελευταία καταγραφή συμβάντος",
                    triggerReason = "Αποτυχία ξεκλειδώματος",
                    mediaList = mediaItems
                )
            )
        }

        if (incidents.isEmpty()) {
            layoutEmptyEvidence.visibility = View.VISIBLE
            rvEvidenceList.visibility = View.GONE
        } else {
            layoutEmptyEvidence.visibility = View.GONE
            rvEvidenceList.visibility = View.VISIBLE
            incidentAdapter.notifyDataSetChanged()
        }
    }

    // Διάλογος επιλογής από 1 έως 6 στήλες
    private fun showColumnsSelectionDialog() {
        val options = arrayOf(
            "1 στήλη",
            "2 στήλες",
            "3 στήλες",
            "4 στήλες",
            "5 στήλες",
            "6 στήλες"
        )
        val currentColumns = prefs.getInt(KEY_EVIDENCE_COLUMNS, 3)
        val selectedIndex = (currentColumns - 1).coerceIn(0, 5)

        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Επιλογή στηλών πλέγματος")
            .setSingleChoiceItems(options, selectedIndex) { dialog, which ->
                val chosenColumns = which + 1
                prefs.edit().putInt(KEY_EVIDENCE_COLUMNS, chosenColumns).apply()
                incidentAdapter.updateColumns(chosenColumns)
                updateColumnsBadge(chosenColumns)
                dialog.dismiss()
            }
            .setNegativeButton("Ακύρωση", null)
            .show()
    }

    private fun updateColumnsBadge(cols: Int) {
        val suffix = if (cols == 1) "στήλη" else "στήλες"
        tvCurrentColumnsBadge.text = "$cols $suffix"
    }

    private fun showAuditLogsDialog() {
        val auditLogs = arrayOf(
            "Σήμερα, 18:40 • Εκκίνηση CatchThief",
            "Σήμερα, 15:10 • Επιτυχές ξεκλείδωμα",
            "Χθες, 22:15 • Αποτυχία ξεκλειδώματος (PIN)",
            "Χθες, 14:02 • Ενεργοποίηση προστασίας"
        )

        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Αρχείο Καταγραφής Συμβάντων")
            .setItems(auditLogs, null)
            .setPositiveButton("Κλείσιμο", null)
            .show()
    }

    private fun openMediaFile(mediaItem: EvidenceMediaItem) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                mediaItem.file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, if (mediaItem.isVideo) "video/*" else "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Δεν βρέθηκε εφαρμογή αναπαραγωγής", Toast.LENGTH_SHORT).show()
        }
    }
}