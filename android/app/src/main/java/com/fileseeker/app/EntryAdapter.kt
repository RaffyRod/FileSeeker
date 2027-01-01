package com.fileseeker.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.util.Locale

class EntryAdapter(
    private val onOpen: (File) -> Unit,
    private val onLong: (File) -> Unit,
) : RecyclerView.Adapter<EntryAdapter.Holder>() {
    private val items = mutableListOf<File>()

    fun submit(next: List<File>) {
        items.clear()
        items.addAll(next)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_entry, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val file = items[position]
        holder.badge.text =
            if (file.isDirectory) {
                "DIR"
            } else {
                file.extension.uppercase(Locale.US).ifBlank { "FILE" }.take(4)
            }
        holder.name.text = file.name
        holder.meta.text = if (file.isDirectory) "Carpeta" else "${file.length() / 1024} KB"
        holder.itemView.setOnClickListener { onOpen(file) }
        holder.itemView.setOnLongClickListener {
            onLong(file)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val badge: TextView = view.findViewById(R.id.badge)
        val name: TextView = view.findViewById(R.id.name)
        val meta: TextView = view.findViewById(R.id.meta)
    }
}
