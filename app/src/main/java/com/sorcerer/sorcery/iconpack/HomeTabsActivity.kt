package com.sorcerer.sorcery.iconpack

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.sorcerer.sorcery.iconpack.databinding.ActivityHomeTabsBinding
import com.sorcerer.sorcery.iconpack.databinding.HomeTabRowBinding
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeTabsActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("display", MODE_PRIVATE) }
    private lateinit var tabs: HomeTabs
    private val rows = Rows()
    private val helper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
        ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0
    ) {
        override fun isLongPressDragEnabled() = false
        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

        override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
            super.onSelectedChanged(viewHolder, actionState)
            viewHolder?.itemView?.setBackgroundResource(R.color.surface)
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            viewHolder.itemView.background = null
        }

        override fun onMove(
            recyclerView: RecyclerView, source: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder
        ) = move(source.bindingAdapterPosition, target.bindingAdapterPosition)
    })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ui = ActivityHomeTabsBinding.inflate(layoutInflater)
        setContentView(ui.root)
        WindowCompat.getInsetsController(window, ui.root).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(ui.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            ui.statusBar.updateLayoutParams { height = bars.top }
            ui.toolbar.setPadding(bars.left, 0, bars.right, 0)
            ui.body.setPadding(bars.left, 0, bars.right, 0)
            // Let rows scroll behind the navigation bar, but stop the last row above it.
            ui.list.setPadding(0, 0, 0, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        ui.toolbar.setNavigationOnClickListener { finish() }
        lifecycleScope.launch {
            // Settings can open before the home catalog finishes loading.
            val defaults = intent.getStringArrayListExtra("tabKeys")
                ?: ViewModelProvider(this@HomeTabsActivity)[IconModel::class.java].catalog
                    .filterNotNull().first().getOrElse {
                        ui.hint.setText(R.string.failed)
                        return@launch
                    }.tabKeys
            tabs = HomeTabs.read(prefs, defaults)
            ui.list.adapter = rows
            helper.attachToRecyclerView(ui.list)
            ui.toolbar.menu.add(R.string.tab_reset).apply {
                setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
                setOnMenuItemClickListener {
                    HomeTabs.reset(prefs)
                    tabs = HomeTabs(defaults)
                    rows.notifyItemRangeChanged(0, rows.itemCount)
                    ui.list.scrollToPosition(0)
                    true
                }
            }
        }
    }

    private fun move(from: Int, to: Int): Boolean {
        if (from !in tabs.order.indices || to !in tabs.order.indices || from == to) return false
        tabs = tabs.move(from, to)
        tabs.save(prefs)
        rows.notifyItemMoved(from, to)
        return true
    }

    private class Row(val ui: HomeTabRowBinding) : RecyclerView.ViewHolder(ui.root)

    private inner class Rows : RecyclerView.Adapter<Row>() {
        override fun getItemCount() = tabs.order.size

        // The listener only starts dragging. ImageButton still handles taps and accessibility clicks.
        @SuppressLint("ClickableViewAccessibility")
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Row {
            val ui = HomeTabRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            val row = Row(ui)
            ui.handle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) helper.startDrag(row)
                false
            }
            ui.handle.setOnClickListener { handle ->
                val index = row.bindingAdapterPosition
                if (index == RecyclerView.NO_POSITION) return@setOnClickListener
                val popup = PopupMenu(handle.context, handle)
                if (index > 0) popup.menu.add(R.string.tab_up).setOnMenuItemClickListener { move(index, index - 1) }
                if (index < itemCount - 1) popup.menu.add(R.string.tab_down).setOnMenuItemClickListener { move(index, index + 1) }
                popup.show()
            }
            return row
        }

        override fun onBindViewHolder(holder: Row, position: Int) {
            val key = tabs.order[position]
            val title = tabTitle(key)
            holder.ui.handle.contentDescription = getString(R.string.tab_move, title)
            holder.ui.toggle.apply {
                text = title
                setOnCheckedChangeListener(null)
                isChecked = key !in tabs.hidden
                setOnCheckedChangeListener { _, checked ->
                    if (checked == (key !in tabs.hidden)) return@setOnCheckedChangeListener
                    val next = tabs.toggle(key)
                    if (next == tabs) {
                        isChecked = true
                        Toast.makeText(context, R.string.tab_last, Toast.LENGTH_SHORT).show()
                    } else {
                        tabs = next
                        tabs.save(prefs)
                    }
                }
            }
        }
    }
}
