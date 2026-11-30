package com.wezdragon.catchthief

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class OnboardingPagerAdapter(activity: FragmentActivity, private val phases: List<PhaseData>) : FragmentStateAdapter(activity) {
    companion object {
        private var staticPhases: List<PhaseData> = emptyList()
        fun getPhase(pos: Int): PhaseData? = staticPhases.getOrNull(pos)
    }
    init { staticPhases = phases }
    override fun getItemCount(): Int = phases.size
    override fun createFragment(position: Int): Fragment = OnboardingPhaseFragment.newInstance(position)
}
