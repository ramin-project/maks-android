package ir.ramin.maks.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch
import ir.ramin.maks.R
import ir.ramin.maks.data.AppCatalog
import ir.ramin.maks.data.Prefs

class AppsAdapter(private val ctx: Context, private val prefs: Prefs) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    sealed class Item {
        data class Header(val title: String) : Item()
        data class App(val entry: AppCatalog.AppEntry) : Item()
    }

    private var items: List<Item> = emptyList()
    private val icons = HashMap<String, Drawable?>()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Item>) {
        items = list
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size
    override fun getItemViewType(position: Int) = if (items[position] is Item.Header) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            object : RecyclerView.ViewHolder(inflater.inflate(R.layout.item_app_header, parent, false)) {}
        } else {
            AppVH(inflater.inflate(R.layout.item_app, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is Item.Header -> (holder.itemView as TextView).text = item.title
            is Item.App -> (holder as AppVH).bind(item.entry)
        }
    }

    private inner class AppVH(v: View) : RecyclerView.ViewHolder(v) {
        private val icon: ImageView = v.findViewById(R.id.iv_icon)
        private val label: TextView = v.findViewById(R.id.tv_label)
        private val sw: MaterialSwitch = v.findViewById(R.id.sw_protect)

        fun bind(e: AppCatalog.AppEntry) {
            label.text = e.label
            icon.setImageDrawable(icons.getOrPut(e.pkg) { AppCatalog.icon(ctx, e.pkg) })
            val prot = e.pkg in prefs.protectedPackages
            sw.setOnCheckedChangeListener(null)
            sw.isChecked = prot
            sw.setOnCheckedChangeListener { _, checked ->
                prefs.setProtected(e.pkg, checked)
            }
            itemView.setOnClickListener { sw.toggle() }
        }
    }
}
