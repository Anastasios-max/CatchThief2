package com.wezdragon.catchthief

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2

class MainActivity : BaseActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var prefs: SecurityPreferences

    private lateinit var btnNavHome: LinearLayout
    private lateinit var btnNavSettings: LinearLayout
    private lateinit var btnNavLogs: LinearLayout

    private lateinit var lineHome: View
    private lateinit var lineSettings: View
    private lateinit var lineLogs: View

    override fun onCreate(savedInstanceState: Bundle?) {
        setupLockscreenBypassFlags()
        super.onCreate(savedInstanceState)

        prefs = SecurityPreferences(this)

        // Έλεγχος εκτέλεσης Onboarding
        if (!prefs.onboardingCompleted) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        viewPager = findViewById(R.id.viewPager)
        
        btnNavHome = findViewById(R.id.btnNavHome)
        btnNavSettings = findViewById(R.id.btnNavSettings)
        btnNavLogs = findViewById(R.id.btnNavLogs)
        
        lineHome = findViewById(R.id.lineHome)
        lineSettings = findViewById(R.id.lineSettings)
        lineLogs = findViewById(R.id.lineLogs)

        viewPager.isUserInputEnabled = true
        viewPager.adapter = MainFragmentAdapter(this)

        btnNavHome.setOnClickListener { viewPager.setCurrentItem(0, true) }
        btnNavSettings.setOnClickListener { viewPager.setCurrentItem(1, true) }
        btnNavLogs.setOnClickListener { viewPager.setCurrentItem(2, true) }

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateBottomNavigationUI(position)
            }
        })
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        setupLockscreenBypassFlags()
    }

    private fun setupLockscreenBypassFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
    }

    private fun updateBottomNavigationUI(position: Int) {
        lineHome.visibility = if (position == 0) View.VISIBLE else View.INVISIBLE
        lineSettings.visibility = if (position == 1) View.VISIBLE else View.INVISIBLE
        lineLogs.visibility = if (position == 2) View.VISIBLE else View.INVISIBLE
    }

    private inner class MainFragmentAdapter(fa: FragmentActivity) : FragmentStateAdapter(fa) {
        override fun getItemCount(): Int = 3

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> StatusFragment()
                1 -> SettingsFragment()
                2 -> EvidenceFragment()
                else -> StatusFragment()
            }
        }
    }
}
