package com.example.project23arcore.furniture

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.project23arcore.R

class FurnitureAdapter(
    private val items: List<FurnitureItem>,
    private val onClick: (FurnitureItem) -> Unit
) : RecyclerView.Adapter<FurnitureAdapter.FurnitureHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FurnitureHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_furniture, parent, false) as TextView
        return FurnitureHolder(view)
    }

    override fun onBindViewHolder(holder: FurnitureHolder, position: Int) {
        val item = items[position]
        holder.textView.text = item.name
        holder.textView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size

    class FurnitureHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)
}

