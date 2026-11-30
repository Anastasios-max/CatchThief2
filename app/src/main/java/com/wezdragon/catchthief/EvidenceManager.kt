package com.wezdragon.catchthief

import android.content.Context
import android.util.Log
import java.io.File

class EvidenceManager(private val context: Context) {

    companion object {
        private const val TAG = "EvidenceManager"
        private const val EVIDENCE_DIR_NAME = "evidence"
    }

    private val evidenceDirectory: File
        get() = File(context.filesDir, EVIDENCE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    /**
     * Επιστρέφει όλα τα έγκυρα αρχεία πειστηρίων που υπάρχουν τοπικά
     */
    fun getStoredEvidenceFiles(): List<File> {
        val dir = evidenceDirectory
        if (!dir.exists()) return emptyList()

        return dir.listFiles()
            ?.filter { it.exists() && it.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    /**
     * Πάροχος καθαρισμού (Google Play Compliance): 
     * Διαγράφει ΟΡΙΣΤΙΚΑ όλα τα τοπικά πειστήρια μετά την επιτυχή αποστολή τους.
     */
    val wipeAllEvidence: Unit
        get() {
            try {
                val dir = evidenceDirectory
                if (dir.exists()) {
                    dir.listFiles()?.forEach { file ->
                        val deleted = file.delete()
                        Log.d(TAG, "🗑️ [WIPE] Διαγραφή αποδεικτικού στοιχείου: ${file.name} -> $deleted")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Σφάλμα κατά το wipe των evidence: ${e.message}")
            }
        }

    /**
     * Ελέγχει και καθαρίζει παλαιά αρχεία αν ο φάκελος ξεπεράσει το όριο μνήμης (π.χ. 25MB)
     */
    fun enforceStorageLimits() {
        try {
            val dir = evidenceDirectory
            if (!dir.exists()) return

            val files = dir.listFiles() ?: return
            val totalSize = files.sumOf { it.length() }
            val maxAllowedSize = 25 * 1024 * 1024L // 25 MB όριο ασφαλείας

            if (totalSize > maxAllowedSize) {
                // Διαγραφή των παλαιότερων αρχείων πρώτα
                files.sortedBy { it.lastModified() }.forEach { file ->
                    if (file.exists()) {
                        file.delete()
                    }
                    if (dir.listFiles()?.sumOf { it.length() } ?: 0L <= maxAllowedSize) {
                        return
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Σφάλμα στον περιορισμό αποθήκευσης: ${e.message}")
        }
    }
}