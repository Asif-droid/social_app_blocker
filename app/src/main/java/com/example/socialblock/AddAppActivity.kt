package com.example.socialblock

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.socialblock.databinding.ActivityAddAppBinding

class AddAppActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddAppBinding

    data class InstalledApp(val packageName: String, val appName: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddAppBinding.inflate(layoutInflater)
        setContentView(binding.root)
        title = "Choose an app"

        val apps = getLaunchableApps()
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = InstalledAppAdapter(apps) { app ->
            showLimitDialog(app)
        }
    }

    private fun getLaunchableApps(): List<InstalledApp> {
        val pm = packageManager
        val ownPackage = packageName
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .filter { it.packageName != ownPackage }
            .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString()) }
            .sortedBy { it.appName.lowercase() }
    }

    private fun showLimitDialog(app: InstalledApp) {
        val input = EditText(this).apply {
            hint = "Minutes per day"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val existing = PrefsManager.getLimits(this).find { it.packageName == app.packageName }
        existing?.let { input.setText(it.limitMinutes.toString()) }

        AlertDialog.Builder(this)
            .setTitle(app.appName)
            .setMessage("Set a daily time limit for this app")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val minutes = input.text.toString().toIntOrNull() ?: 0
                if (minutes > 0) {
                    PrefsManager.addOrUpdateLimit(
                        this,
                        AppLimit(app.packageName, app.appName, minutes)
                    )
                }
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    class InstalledAppAdapter(
        private val apps: List<InstalledApp>,
        private val onClick: (InstalledApp) -> Unit
    ) : RecyclerView.Adapter<InstalledAppAdapter.VH>() {

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val text: TextView = itemView.findViewById(android.R.id.text1)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_1, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val app = apps[position]
            holder.text.text = app.appName
            holder.text.setPadding(32, 32, 32, 32)
            holder.itemView.setOnClickListener { onClick(app) }
        }

        override fun getItemCount(): Int = apps.size
    }
}
