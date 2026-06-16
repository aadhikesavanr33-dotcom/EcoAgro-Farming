package com.example.smartkhet_1

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PostAdapter(private val list: List<Post>) :
    RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    // ViewHolder class
    class PostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val text: TextView = itemView.findViewById(android.R.id.text1)
    }

    // Inflate layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return PostViewHolder(view)
    }

    // Bind data
    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        holder.text.text = list[position].text
        holder.text.setTextColor(android.graphics.Color.parseColor("#333333"))
    }

    override fun getItemCount(): Int = list.size
}