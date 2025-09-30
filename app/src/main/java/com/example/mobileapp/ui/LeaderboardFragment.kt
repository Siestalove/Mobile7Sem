package com.example.mobileapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ListView
import android.widget.SimpleAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.mobileapp.R
import com.example.mobileapp.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        viewLifecycleOwner.lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                val db = AppDatabase.get(requireContext())
                db.scoreDao().getLeaderboard(50).map {
                    mapOf("name" to it.name, "score" to it.best.toString())
                }
            }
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
}


