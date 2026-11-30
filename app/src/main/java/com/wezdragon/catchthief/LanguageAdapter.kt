package com.wezdragon.catchthief

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.wezdragon.catchthief.onboarding.LanguageOption

class LanguageAdapter(
    private val languages: List<LanguageOption>,
    private val onLanguageSelected: (LanguageOption) -> Unit
) : RecyclerView.Adapter<LanguageAdapter.LanguageViewHolder>() {

    class LanguageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvFlag: TextView = itemView.findViewById(R.id.tvItemFlag)
        val tvLangName: TextView = itemView.findViewById(R.id.tvItemLangName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LanguageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_language_flag, parent, false)
        return LanguageViewHolder(view)
    }

    override fun onBindViewHolder(holder: LanguageViewHolder, position: Int) {
        val item = languages[position]
        holder.tvFlag.text = item.flag
        holder.tvLangName.text = item.nativeName
        holder.itemView.setOnClickListener {
            onLanguageSelected(item)
        }
    }

    override fun getItemCount(): Int = languages.size
}