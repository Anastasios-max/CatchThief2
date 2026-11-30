package com.wezdragon.catchthief

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment

/**
 * Μία φάση onboarding.
 * - Language selector: VISIBLE ΜΟΝΟ αν position == 0 (Φάση 1).
 * - Στις Φάσεις 2-8: GONE - καθόλου επιλογή γλώσσας, για να μην μπερδεύεται ο χρήστης.
 * - Όταν αλλάζει γλώσσα στη Φάση 1 -> LanguageHelper.applyAndRecreate() -> αλλάζει ΠΑΝΤΟΥ:
 *   όλες οι φάσεις, Home, Settings, Evidence. Γιατί όλα τα Activities κάνουν wrap() στο attachBaseContext.
 */
class OnboardingPhaseFragment : Fragment() {
    companion object {
        private const val ARG_POS = "pos"
        fun newInstance(pos: Int) = OnboardingPhaseFragment().apply { arguments = Bundle().apply { putInt(ARG_POS, pos) } }
    }

    private var phase: PhaseData? = null
    private var position: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        position = arguments?.getInt(ARG_POS, 0) ?: 0
        // Οι φάσεις είναι στην Activity - τις παίρνουμε από το adapter / Activity
        val act = activity as? OnboardingActivity
        // Θα τις περάσουμε μέσω adapter - για απλότητα, τις διαβάζουμε από το static list στο adapter
        phase = OnboardingPagerAdapter.getPhase(position)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_onboarding_phase, container, false)
        val p = phase ?: return view

        view.findViewById<TextView>(R.id.phaseTitle).setText(p.titleRes)
        view.findViewById<TextView>(R.id.phaseSubtitle).setText(p.subtitleRes)
        val lines = listOf(
            view.findViewById<TextView>(R.id.phaseLine1),
            view.findViewById<TextView>(R.id.phaseLine2),
            view.findViewById<TextView>(R.id.phaseLine3),
            view.findViewById<TextView>(R.id.phaseLine4)
        )
        p.linesRes.forEachIndexed { i, res -> if (i < lines.size) lines[i].setText(res) }

        // ΓΛΩΣΣΑ - ΜΟΝΟ ΦΑΣΗ 1
        val langContainer = view.findViewById<View>(R.id.languageSelectorContainer)
        val spinner = view.findViewById<Spinner>(R.id.languageSpinner)
        if (position == 0) {
            langContainer.visibility = View.VISIBLE
            val codes = LanguageHelper.SUPPORTED
            val names = codes.map { code ->
                // Εμφάνιση ονόματος γλώσσας στη δική της γλώσσα + κωδικό
                val loc = try { java.util.Locale.forLanguageTag(code) } catch (e: Exception) { java.util.Locale.ENGLISH }
                val display = loc.getDisplayLanguage(loc).replaceFirstChar { it.uppercase() }
                "$display ($code)"
            }
            val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, names)
            spinner.adapter = adapter
            val current = LanguageHelper.getLanguage(requireContext())
            val idx = codes.indexOf(current).takeIf { it >= 0 } ?: 0
            spinner.setSelection(idx, false)
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, v: View?, pos: Int, id: Long) {
                    val chosen = codes[pos]
                    if (chosen != LanguageHelper.getLanguage(requireContext())) {
                        // ΠΡΑΓΜΑΤΙΚΗ αλλαγή - αποθηκεύεται και κάνει recreate σε ΟΛΟ το app
                        LanguageHelper.applyAndRecreate(requireActivity(), chosen)
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        } else {
            langContainer.visibility = View.GONE
        }
        return view
    }
}
