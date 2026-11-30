package com.wezdragon.catchthief

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.wezdragon.catchthief.databinding.FragmentEvidenceBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EvidenceFragment : Fragment() {

    private var _binding: FragmentEvidenceBinding? = null
    private val binding get() = _binding!!

    private val evidenceFiles = mutableListOf<File>()
    private var fileAdapter: CyberEvidenceAdapter? = null

    private fun getActiveLangCode(ctx: Context = requireContext()): String {
        val saved = OnboardingPrefsHelper.getSelectedLanguage(ctx)
        if (saved.isNotBlank()) return saved
        val temp = ctx.getSharedPreferences("wezdragon_onboarding_runtime", Context.MODE_PRIVATE)
            .getString("temp_selected_language", "el")
        return temp?.takeIf { it.isNotBlank() } ?: "el"
    }

    private fun isGreek(ctx: Context = requireContext()): Boolean {
        return getActiveLangCode(ctx).lowercase(Locale.ROOT).startsWith("el")
    }

    private fun tr(resName: String, elFallback: String, enFallback: String): String {
        val ctx = context ?: return if (isGreek()) elFallback else enFallback
        val resId = ctx.resources.getIdentifier(resName, "string", ctx.packageName)
        if (resId != 0) {
            val str = ctx.getString(resId)
            if (str.isNotBlank()) return str
        }
        return if (isGreek(ctx)) elFallback else enFallback
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEvidenceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvEvidenceList.layoutManager = LinearLayoutManager(requireContext())
        val activeLocale = Locale.forLanguageTag(getActiveLangCode())
        val adapter = CyberEvidenceAdapter(
            files = evidenceFiles,
            locale = activeLocale,
            onItemClick = { file -> openFile(file) },
            onItemLongClick = { file -> confirmDeleteFile(file) }
        )
        fileAdapter = adapter
        binding.rvEvidenceList.adapter = adapter

        binding.btnClearEvidence.setOnClickListener {
            if (evidenceFiles.isEmpty()) {
                Toast.makeText(
                    requireContext(),
                    tr(
                        "toast_evidence_already_empty",
                        "Ο φάκελος πειστηρίων είναι ήδη άδειος",
                        "Evidence folder is already empty"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            confirmClearAll()
        }

        loadEvidenceFiles()
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.let {
            SecurityPreferences(it).resetFailedAttempts()
        }
        loadEvidenceFiles()
    }

    private fun loadEvidenceFiles() {
        val ctx = context ?: return
        val currentBinding = _binding ?: return
        evidenceFiles.clear()

        val evidenceDir = File(ctx.filesDir, "evidence")
        if (evidenceDir.exists()) {
            val files = evidenceDir.listFiles()?.filter { it.isFile && it.length() > 0 }
            if (files != null) {
                evidenceFiles.addAll(files)
            }
        }

        evidenceFiles.sortByDescending { it.lastModified() }

        val recordedLabel = tr(
            "evidence_files_recorded",
            "αρχεία καταγεγραμμένα",
            "files recorded"
        )
        currentBinding.tvEvidenceCount.text = "${evidenceFiles.size} $recordedLabel"
        currentBinding.tvEmptyState.visibility = if (evidenceFiles.isEmpty()) View.VISIBLE else View.GONE
        currentBinding.rvEvidenceList.visibility = if (evidenceFiles.isEmpty()) View.GONE else View.VISIBLE

        fileAdapter?.notifyDataSetChanged()
    }

    private fun openFile(file: File) {
        val ctx = context ?: return
        try {
            val uri: Uri = FileProvider.getUriForFile(
                ctx,
                "${ctx.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(file))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                ctx,
                tr(
                    "toast_no_viewer_app",
                    "Δεν βρέθηκε κατάλληλη εφαρμογή προβολής",
                    "No suitable viewer app found"
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun confirmDeleteFile(file: File) {
        val ctx = context ?: return
        val msgPrefix = tr(
            "dialog_delete_file_message",
            "Θέλετε να διαγραφεί το αρχείο",
            "Do you want to delete the file"
        )
        AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(tr("dialog_delete_file_title", "Διαγραφή Πειστηρίου", "Delete Evidence"))
            .setMessage("$msgPrefix ${file.name};")
            .setPositiveButton(tr("btn_delete", "Διαγραφή", "Delete")) { _, _ ->
                if (file.delete()) {
                    loadEvidenceFiles()
                    Toast.makeText(
                        ctx,
                        tr("toast_file_deleted", "Το αρχείο διαγράφηκε", "File deleted"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(tr("btn_cancel", "Άκυρο", "Cancel"), null)
            .show()
    }

    private fun confirmClearAll() {
        val ctx = context ?: return
        AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(tr("dialog_clear_all_title", "Εκκαθάριση Όλων", "Clear All"))
            .setMessage(
                tr(
                    "dialog_clear_all_message",
                    "Θα διαγραφούν οριστικά όλα τα καταγεγραμμένα πειστήρια. Συνέχεια;",
                    "All recorded evidence will be permanently deleted. Continue?"
                )
            )
            .setPositiveButton(tr("btn_clear", "Εκκαθάριση", "Clear")) { _, _ ->
                val evidenceDir = File(ctx.filesDir, "evidence")
                evidenceDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
                loadEvidenceFiles()
                Toast.makeText(
                    ctx,
                    tr("toast_all_evidence_deleted", "Όλα τα πειστήρια διαγράφηκαν", "All evidence deleted"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(tr("btn_cancel", "Άκυρο", "Cancel"), null)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding?.btnClearEvidence?.setOnClickListener(null)
        _binding?.rvEvidenceList?.adapter = null
        fileAdapter = null
        _binding = null
    }

    class CyberEvidenceAdapter(
        private val files: List<File>,
        private val locale: Locale,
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
            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", locale)
                .format(Date(file.lastModified()))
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

        override fun getItemCount(): Int = files.size
    }
}