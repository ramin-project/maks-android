package ir.ramin.maks.ui

import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ir.ramin.maks.R
import ir.ramin.maks.data.AppCatalog
import ir.ramin.maks.data.Prefs
import java.util.concurrent.Executors

class AppsFragment : Fragment(R.layout.fragment_apps) {

    private val io = Executors.newSingleThreadExecutor()
    private var all: List<AppCatalog.AppEntry> = emptyList()
    private lateinit var adapter: AppsAdapter
    private var query = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        adapter = AppsAdapter(ctx, Prefs(ctx))
        val recycler = view.findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(ctx)
        recycler.adapter = adapter
        view.findViewById<EditText>(R.id.et_search).doAfterTextChanged {
            query = it?.toString().orEmpty().trim()
            applyFilter()
        }
        val loading = view.findViewById<View>(R.id.loading)
        loading.visibility = View.VISIBLE
        val app = ctx.applicationContext
        io.execute {
            val apps = AppCatalog.launchableApps(app)
            view.post {
                if (this.view == null) return@post
                all = apps
                loading.visibility = View.GONE
                applyFilter()
            }
        }
    }

    override fun onDestroy() {
        io.shutdownNow()
        super.onDestroy()
    }

    private fun applyFilter() {
        val q = query
        val filtered = if (q.isEmpty()) all else all.filter {
            it.label.contains(q, ignoreCase = true) || it.pkg.contains(q, ignoreCase = true)
        }
        val items = ArrayList<AppsAdapter.Item>()
        val pri = filtered.filter { it.priority }
        val others = filtered.filter { !it.priority }
        if (pri.isNotEmpty()) {
            items.add(AppsAdapter.Item.Header("شبکه‌های اجتماعی"))
            pri.forEach { items.add(AppsAdapter.Item.App(it)) }
        }
        if (others.isNotEmpty()) {
            items.add(AppsAdapter.Item.Header("سایر برنامه‌ها"))
            others.forEach { items.add(AppsAdapter.Item.App(it)) }
        }
        if (items.isEmpty() && all.isNotEmpty()) items.add(AppsAdapter.Item.Header("برنامه‌ای پیدا نشد"))
        adapter.submit(items)
    }
}
