package com.wezdragon.catchthief

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment

class SettingsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_settings, container, false)

        val rowFailedAttempts = view.findViewById<LinearLayout>(R.id.rowFailedAttempts)
        rowFailedAttempts?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Failed unlock")
                .setMessage("Επιλέξατε ρύθμιση για τις αποτυχημένες προσπάθειες.")
                .setPositiveButton("OK", null)
                .show()
        }

        return view
    }
}
