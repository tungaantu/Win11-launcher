package com.tap.win11launcher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class DriveInfo(
    val label: String,
    val path: String,
    val totalBytes: Long,
    val freeBytes: Long
) {
    val usedBytes: Long get() = totalBytes - freeBytes
    val usagePercent: Int get() = if (totalBytes > 0) ((usedBytes * 100) / totalBytes).toInt() else 0
}

class DriveAdapter(
    private var drives: List<DriveInfo>,
    private val onDriveClick: (DriveInfo) -> Unit
) : RecyclerView.Adapter<DriveAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.driveIcon)
        val name: TextView = view.findViewById(R.id.driveName)
        val progress: ProgressBar = view.findViewById(R.id.driveProgress)
        val space: TextView = view.findViewById(R.id.driveSpace)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_drive_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val drive = drives[position]

        holder.name.text = drive.label
        holder.progress.progress = drive.usagePercent
        holder.space.text = "${formatSize(drive.freeBytes)} free of ${formatSize(drive.totalBytes)}"

        // Use warning color if drive is >90% full
        if (drive.usagePercent > 90) {
            holder.progress.progressDrawable =
                holder.itemView.context.getDrawable(R.drawable.bg_drive_progress_warning)
        } else {
            holder.progress.progressDrawable =
                holder.itemView.context.getDrawable(R.drawable.bg_drive_progress)
        }

        holder.icon.setImageResource(R.drawable.ic_drive_card)
        holder.itemView.setOnClickListener { onDriveClick(drive) }
    }

    override fun getItemCount() = drives.size

    fun updateDrives(newDrives: List<DriveInfo>) {
        drives = newDrives
        notifyDataSetChanged()
    }

    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = digitGroups.coerceIn(0, units.size - 1)
        return String.format("%.1f %s", bytes / Math.pow(1024.0, index.toDouble()), units[index])
    }
}
