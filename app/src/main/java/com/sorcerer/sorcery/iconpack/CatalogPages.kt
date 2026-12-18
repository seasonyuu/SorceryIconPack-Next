package com.sorcerer.sorcery.iconpack

import android.graphics.Rect
import android.os.Bundle
import android.os.Parcelable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.BundleCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.StatefulAdapter
import com.sorcerer.sorcery.iconpack.databinding.CatalogPageBinding

/** ViewPager2 owns the current page. Each category owns its grid's scroll position. */
internal class CatalogPages(
    private val keys: List<String>,
    private val catalog: IconRepository,
    private val columns: Int,
    private val createIcons: () -> Icons
) : RecyclerView.Adapter<CatalogPages.Page>(), StatefulAdapter {
    private val bound = mutableSetOf<Page>()
    private val positions = Bundle()
    private var padding = Rect()

    class Page(val ui: CatalogPageBinding, val icons: Icons) : RecyclerView.ViewHolder(ui.root) {
        lateinit var key: String
    }

    override fun getItemCount() = keys.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Page {
        val ui = CatalogPageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Page(ui, createIcons())
    }

    override fun onBindViewHolder(holder: Page, position: Int) {
        val key = keys[position]
        holder.key = key
        bound.add(holder)
        val grid = holder.ui.grid
        val icons = holder.icons
        icons.installedEntries = if (key == "installed") catalog.installedEntriesByIcon else emptyMap()
        icons.items = catalog.gridItems(key)
        holder.ui.empty.isVisible = icons.items.isEmpty()
        grid.setPadding(padding.left, 0, padding.right, padding.bottom)
        grid.layoutManager = GridLayoutManager(grid.context, columns).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                init {
                    isSpanIndexCacheEnabled = true
                    isSpanGroupIndexCacheEnabled = true
                }

                override fun getSpanSize(position: Int) =
                    if (icons.getItemViewType(position) == R.layout.icon_heading) columns else 1
            }
            onRestoreInstanceState(BundleCompat.getParcelable(positions, key, Parcelable::class.java))
        }
        grid.adapter = icons
    }

    private fun savePosition(page: Page) {
        positions.putParcelable(page.key, page.ui.grid.layoutManager?.onSaveInstanceState())
    }

    override fun onViewRecycled(holder: Page) {
        savePosition(holder)
        bound.remove(holder)
        holder.ui.grid.adapter = null
    }

    override fun saveState(): Parcelable {
        bound.forEach(::savePosition)
        return Bundle(positions)
    }

    override fun restoreState(state: Parcelable) {
        positions.putAll(state as Bundle)
    }

    fun setPadding(insets: Rect) {
        padding = insets
        bound.forEach { it.ui.grid.setPadding(insets.left, 0, insets.right, insets.bottom) }
    }

    fun stopScrolling() = bound.forEach { it.ui.grid.stopScroll() }

    fun refreshLabels() = bound.forEach { it.icons.notifyItemRangeChanged(0, it.icons.itemCount) }
}
