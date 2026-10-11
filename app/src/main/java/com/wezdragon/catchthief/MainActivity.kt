package com.wezdragon.catchthief

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2

class MainActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var btnNavHome: LinearLayout
    private lateinit var btnNavSettings: LinearLayout
    private lateinit var btnNavLogs: LinearLayout

    private lateinit var lineHome: View
    private lateinit var lineSettings: View
    private lateinit var lineLogs: View

    private val colorActive = Color.parseColor("#00E5FF")   // Κυανό χρώμα ενεργού tab
    private val colorInactive = Color.parseColor("#FFFFFF") // Λευκό χρώμα ανενεργού tab

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewPager = findViewById(R.id.viewPager)
        btnNavHome = findViewById(R.id.btnNavHome)
        btnNavSettings = findViewById(R.id.btnNavSettings)
        btnNavLogs = findViewById(R.id.btnNavLogs)

        lineHome = findViewById(R.id.lineHome)
        lineSettings = findViewById(R.id.lineSettings)
        lineLogs = findViewById(R.id.lineLogs)

        viewPager.adapter = MainFragmentAdapter(this)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateIndicator(position)
            }
        })

        btnNavHome.setOnClickListener { viewPager.currentItem = 0 }
        btnNavSettings.setOnClickListener { viewPager.currentItem = 1 }
        btnNavLogs.setOnClickListener { viewPager.currentItem = 2 }

        // Αρχικοποίηση στην 1η καρτέλα κατά το άνοιγμα
        updateIndicator(0)
    }

    private fun updateIndicator(position: Int) {
        // Διαχείριση ορατότητας γραμμής
        lineHome.visibility = if (position == 0) View.VISIBLE else View.INVISIBLE
        lineSettings.visibility = if (position == 1) View.VISIBLE else View.INVISIBLE
        lineLogs.visibility = if (position == 2) View.VISIBLE else View.INVISIBLE

        // Ανάκτηση των ImageView από το κάθε κουμπί
        val iconHome = btnNavHome.getChildAt(0) as? ImageView
        val iconSettings = btnNavSettings.getChildAt(0) as? ImageView
        val iconLogs = btnNavLogs.getChildAt(0) as? ImageView

        // Ενημέρωση χρώματος για Home και Settings
        iconHome?.setColorFilter(if (position == 0) colorActive else colorInactive)
        iconSettings?.setColorFilter(if (position == 1) colorActive else colorInactive)

        // Ειδικός χειρισμός για το εικονίδιο του κλέφτη:
        // Όταν είναι ενεργό (position == 2), καθαρίζουμε το filter για να φανούν μάσκα, μάτια κλπ.
        // Όταν είναι ανενεργό, γίνεται λευκό.
        if (position == 2) {
            iconLogs?.clearColorFilter()
        } else {
            iconLogs?.setColorFilter(colorInactive)
        }
    }

    private class MainFragmentAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
        override fun getItemCount(): Int = 3

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> HomeFragment()
                1 -> SettingsFragment()
                2 -> LogsFragment()
                else -> HomeFragment()
            }
        }
    }
}
