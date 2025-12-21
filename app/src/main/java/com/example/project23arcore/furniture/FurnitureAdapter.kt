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
            .inflate(R.layout.item_furniture, parent, false)
        return FurnitureHolder(view)
    }

    override fun onBindViewHolder(holder: FurnitureHolder, position: Int) {
        val item = items[position]
        holder.nameView.text = item.name
        // In a real app, you might load a specific preview image here.
        // For now, we use the default icon set in XML.
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size

    class FurnitureHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
        val nameView: TextView = view.findViewById(R.id.furnitureName)
        val iconView: android.widget.ImageView = view.findViewById(R.id.furnitureIcon)
    }
}

