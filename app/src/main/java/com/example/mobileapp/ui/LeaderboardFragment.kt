package com.example.mobileapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ListView
import android.widget.SimpleAdapter
import androidx.fragment.app.Fragment
import com.example.mobileapp.R

class LeaderboardFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_leaderboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val listView: ListView = view.findViewById(R.id.leaderboardList)
        val prefs = requireContext().getSharedPreferences("game_settings", 0)
        val all = prefs.all
        val items = all.entries
            .filter { it.key.startsWith("best_") && it.value is Int }
            .map { entry ->
                val name = entry.key.removePrefix("best_")
                val score = entry.value as Int
                mapOf("name" to name, "score" to score.toString())
            }
            .sortedByDescending { it["score"]?.toIntOrNull() ?: 0 }
        val adapter = SimpleAdapter(
            requireContext(),
            items,
            android.R.layout.simple_list_item_2,
            arrayOf("name", "score"),
            intArrayOf(android.R.id.text1, android.R.id.text2)
        )
        listView.adapter = adapter
    }
}


