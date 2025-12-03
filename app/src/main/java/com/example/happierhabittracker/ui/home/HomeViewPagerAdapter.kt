package com.example.happierhabittracker.ui.home

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.happierhabittracker.ui.home.tabs.OverallFragment
import com.example.happierhabittracker.ui.home.tabs.TodayFragment
import com.example.happierhabittracker.ui.home.tabs.WeeklyFragment

/**
 * ViewPager2 Adapter for Home tabs
 * Manages three fragments: Today, Weekly, Overall
 */
class HomeViewPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> TodayFragment()
            1 -> WeeklyFragment()
            2 -> OverallFragment()
            else -> TodayFragment()
        }
    }
}