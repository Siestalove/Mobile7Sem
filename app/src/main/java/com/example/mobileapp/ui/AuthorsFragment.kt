package com.example.mobileapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.mobileapp.R
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView

class AuthorsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_authors, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val listView: ListView = view.findViewById(R.id.authorsListView)
        val authors = listOf(
            Author("Андрей Бурдинский", R.mipmap.ic_launcher_round),
            Author("Глеб Жиглов", R.mipmap.ic_launcher_round),
            Author("Матвей Игошин", R.mipmap.ic_launcher_round)
        )
        listView.adapter = AuthorsAdapter(authors)
    }
}

data class Author(val name: String, val imageRes: Int)

class AuthorsAdapter(private val authors: List<Author>) : BaseAdapter() {
    override fun getCount(): Int = authors.size
    override fun getItem(position: Int): Any = authors[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(parent?.context)
            .inflate(R.layout.item_author, parent, false)
        val image: ImageView = view.findViewById(R.id.authorImage)
        val name: TextView = view.findViewById(R.id.authorName)
        val author = authors[position]
        image.setImageResource(author.imageRes)
        name.text = author.name
        return view
    }
}

