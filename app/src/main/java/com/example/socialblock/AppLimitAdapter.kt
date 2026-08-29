package com.example.socialblock

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.socialblock.databinding.ItemAppLimitBinding

class AppLimitAdapter(
    private var items: MutableList<AppLimit>,
    private val onRemoveClicked: (AppLimit) -> Unit
) : RecyclerView.Adapter<AppLimitAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAppLimitBinding) : RecyclerView.ViewHolder(binding.root)

    fun updateData(newItems: List<AppLimit>) {
        items = newItems.toMutableList()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppLimitBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.textAppName.text = item.appName
        holder.binding.textLimit.text = "${item.limitMinutes} min / day"
        holder.binding.buttonRemove.setOnClickListener { onRemoveClicked(item) }
    }

    override fun getItemCount(): Int = items.size
}
