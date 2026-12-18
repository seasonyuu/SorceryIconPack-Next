package com.sorcerer.sorcery.iconpack

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.sorcerer.sorcery.iconpack.databinding.IconCellBinding
import com.sorcerer.sorcery.iconpack.databinding.IconHeadingBinding

internal class Icons(
    private val showNames: () -> Boolean,
    private val select: (Icon, IconCellBinding, List<LaunchEntry>) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private class IconHolder(val cell: IconCellBinding) : RecyclerView.ViewHolder(cell.root)
    private class HeadingHolder(val title: TextView) : RecyclerView.ViewHolder(title) {
        init { ViewCompat.setAccessibilityHeading(title, true) }
    }

    var installedEntries: Map<String, List<LaunchEntry>> = emptyMap()
    var items = emptyList<GridItem>()
    override fun getItemCount() = items.size
    override fun getItemViewType(position: Int) =
        if (items[position] is SectionHeading) R.layout.icon_heading else R.layout.icon_cell

    override fun onCreateViewHolder(parent: ViewGroup, type: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (type == R.layout.icon_heading) {
            HeadingHolder(IconHeadingBinding.inflate(inflater, parent, false).root)
        } else {
            IconHolder(IconCellBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is HeadingHolder) {
            holder.title.text = (items[position] as SectionHeading).title
            return
        }
        val icon = items[position] as Icon
        with((holder as IconHolder).cell) {
            image.alpha = 1f
            label.alpha = 1f
            image.setImageResource(icon.resource)
            label.isVisible = showNames()
            label.text = icon.name
            root.contentDescription = icon.name
            root.setOnClickListener { select(icon, holder.cell, installedEntries[icon.id].orEmpty()) }
        }
    }
}
