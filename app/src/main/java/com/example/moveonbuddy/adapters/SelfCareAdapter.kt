package com.example.moveonbuddy.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.moveonbuddy.R
import com.example.moveonbuddy.models.SelfCareItem

class SelfCareAdapter(private var items: List<SelfCareItem>) : 
    RecyclerView.Adapter<SelfCareAdapter.SelfCareViewHolder>() {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SelfCareViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_self_care, parent, false)
        return SelfCareViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: SelfCareViewHolder, position: Int) {
        holder.bind(items[position])
    }
    
    override fun getItemCount(): Int = items.size
    
    fun updateItems(newItems: List<SelfCareItem>) {
        this.items = newItems
        notifyDataSetChanged()
    }
    
    class SelfCareViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivSelfCareIcon)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvSelfCareTitle)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvSelfCareDescription)
        
        fun bind(item: SelfCareItem) {
            ivIcon.setImageResource(item.iconResId)
            tvTitle.text = item.title
            tvDescription.text = item.description
        }
    }
} 