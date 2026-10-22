package com.wezdragon.catchthief

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment

class LogsFragment : Fragment() {

    private var currentColumns: Int = 3

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val root = inflater.inflate(R.layout.fragment_evidence, container, false)

        val tvEvidenceHeaderTitle: TextView? = root.findViewById(R.id.tvEvidenceHeaderTitle)
        val tvCurrentColumnsBadge: TextView = root.findViewById(R.id.tvCurrentColumnsBadge)
        val btnChangeGridColumns: ImageView = root.findViewById(R.id.btnChangeGridColumns)
        val btnShowAuditLogs: TextView = root.findViewById(R.id.btnShowAuditLogs)

        // 1. Τίτλος οθόνης
        tvEvidenceHeaderTitle?.text = getString(R.string.title_evidence_logs)

        // 2. Κουμπί αρχείων καταγραφής
        btnShowAuditLogs.text = getString(R.string.logs_show_toggle)

        // 3. Ετικέτα στηλών
        fun updateColumnsBadge(columns: Int) {
            tvCurrentColumnsBadge.text = if (columns == 1) {
                getString(R.string.column_single)
            } else {
                getString(R.string.columns_multiple, columns)
            }
        }

        updateColumnsBadge(currentColumns)

        val toggleColumns = View.OnClickListener {
            currentColumns = when (currentColumns) {
                1 -> 2
                2 -> 3
                else -> 1
            }
            updateColumnsBadge(currentColumns)
        }

        btnChangeGridColumns.setOnClickListener(toggleColumns)
        tvCurrentColumnsBadge.setOnClickListener(toggleColumns)

        btnShowAuditLogs.setOnClickListener {
            // Ενέργεια προβολής αρχείων καταγραφής
        }

        return root
    }
}
