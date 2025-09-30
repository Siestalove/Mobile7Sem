package com.example.mobileapp

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import com.example.mobileapp.R
import com.example.mobileapp.ui.TabsPagerAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import androidx.viewpager2.widget.ViewPager2

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val viewPager: ViewPager2 = findViewById(R.id.viewPager)
        val tabLayout: TabLayout = findViewById(R.id.tabLayout)

        viewPager.adapter = TabsPagerAdapter(this)

        val tabTitles = listOf(
            "Игра",
            "Авторизация",
            "Правила",
            "Авторы",
            "Настройки",
            "Лидеры"
        )

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()
    }
}