package com.example.applister

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

data class AppEntry(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val apps = loadApps()

        // "Print" the list to Logcat too (filter by tag AppLister).
        Log.i("AppLister", "Found ${apps.size} launchable apps:")
        apps.forEach { Log.i("AppLister", "${it.label}  (${it.pkg})") }

        title = "Apps (${apps.size})"

        val list = ListView(this)
        list.adapter = AppAdapter(apps)
        list.setOnItemClickListener { _, _, pos, _ ->
            val app = apps[pos]
            val launch = packageManager.getLaunchIntentForPackage(app.pkg)
            if (launch != null) startActivity(launch)
            else Toast.makeText(this, "Can't launch ${app.label}", Toast.LENGTH_SHORT).show()
        }
        setContentView(list)
    }

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName } // hide ourselves
            .map {
                AppEntry(
                    label = it.loadLabel(packageManager).toString(),
                    pkg = it.activityInfo.packageName,
                    icon = it.loadIcon(packageManager)
                )
            }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    private inner class AppAdapter(private val apps: List<AppEntry>) : BaseAdapter() {
        private val dp = resources.displayMetrics.density

        override fun getCount() = apps.size
        override fun getItem(position: Int) = apps[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val row = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val pad = (12 * dp).toInt()
                setPadding(pad, pad, pad, pad)
                addView(ImageView(context), LinearLayout.LayoutParams((40 * dp).toInt(), (40 * dp).toInt()))
                addView(TextView(context).apply {
                    setPadding((16 * dp).toInt(), 0, 0, 0)
                    textSize = 16f
                })
            }
            val app = apps[position]
            (row.getChildAt(0) as ImageView).setImageDrawable(app.icon)
            (row.getChildAt(1) as TextView).text = "${app.label}\n${app.pkg}"
            return row
        }
    }
}
