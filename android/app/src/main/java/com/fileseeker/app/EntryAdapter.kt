package com.fileseeker.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.util.Locale

class EntryAdapter(
    private val onOpen: (File) -> Unit,
    private val onLong: (File) -> Unit,
    private val onActions: (File) -> Unit,
    private val onShare: (File) -> Unit,
) : RecyclerView.Adapter<EntryAdapter.Holder>() {
    private val items = mutableListOf<File>()
    var trashNames = false

    fun submit(next: List<File>) {
        items.clear()
        items.addAll(next)
        notifyDataSetChanged()
    }

    fun displayName(file: File): String {
        if (!trashNames) return file.name
        val split = file.name.indexOf('_')
        if (split <= 0) return file.name
        val prefix = file.name.substring(0, split)
        if (prefix.all { it.isDigit() }) return file.name.substring(split + 1)
        return file.name
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_entry, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(
        holder: Holder,
        position: Int,
    ) {
        val file = items[position]
        holder.badge.text =
            if (file.isDirectory) {
                "DIR"
            } else {
                displayName(file)
                    .substringAfterLast('.', "")
                    .uppercase(Locale.US)
                    .ifBlank { "FILE" }
                    .take(4)
            }
        holder.name.text = displayName(file)
        holder.meta.text = if (file.isDirectory) "Carpeta" else "${file.length() / 1024} KB"
        holder.itemView.setOnClickListener { onOpen(file) }
        holder.itemView.setOnLongClickListener {
            onLong(file)
            true
        }
        val shareRow = !trashNames && !file.isDirectory
        holder.actions.text = if (shareRow) "Compartir" else "Más"
        holder.actions.setOnClickListener {
            if (shareRow) onShare(file) else onActions(file)
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val badge: TextView = view.findViewById(R.id.badge)
        val name: TextView = view.findViewById(R.id.name)
        val meta: TextView = view.findViewById(R.id.meta)
        val actions: Button = view.findViewById(R.id.actions)
    }
}
