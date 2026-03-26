package com.tap.win11launcher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ViewMode(val label: String) {
    EXTRA_LARGE_ICONS("Extra large icons"),
    LARGE_ICONS("Large icons"),
    MEDIUM_ICONS("Medium icons"),
    SMALL_ICONS("Small icons"),
    LIST("List"),
    DETAILS("Details"),
    TILES("Tiles")
}

class FileAdapter(
    private var items: List<FileItem>,
    private val onItemClick: (FileItem) -> Unit,
    private val onItemLongClick: (FileItem, View) -> Unit = { _, _ -> }
) : RecyclerView.Adapter<FileAdapter.ViewHolder>() {

    var viewMode: ViewMode = ViewMode.LIST
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    var showExtensions: Boolean = true
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.fileIcon)
        val name: TextView = view.findViewById(R.id.fileName)
        val info: TextView? = view.findViewById(R.id.fileInfo)
        val date: TextView? = view.findViewOrNull(R.id.fileDate)
        val type: TextView? = view.findViewOrNull(R.id.fileType)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val layoutId = when (viewMode) {
            ViewMode.DETAILS -> R.layout.item_file_details
            ViewMode.LIST, ViewMode.SMALL_ICONS -> R.layout.item_file
            else -> R.layout.item_file_grid
        }
        val view = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        val displayName = if (showExtensions || item.isDirectory) item.name
            else item.name.substringBeforeLast('.', item.name)
        holder.name.text = displayName

        if (item.isDirectory) {
            holder.icon.setImageResource(R.drawable.ic_folder)
            holder.info?.text = if (viewMode == ViewMode.DETAILS) "" else "Folder"
        } else {
            holder.icon.setImageResource(getFileIcon(item.name))
            holder.info?.text = if (viewMode == ViewMode.DETAILS)
                formatSize(item.size) else "${formatSize(item.size)} • ${formatDate(item.lastModified)}"
        }

        // Details mode columns
        if (viewMode == ViewMode.DETAILS) {
            holder.date?.text = formatDate(item.lastModified)
            holder.type?.text = if (item.isDirectory) "Folder" else getFileType(item.name)
        }

        // Scale icon size based on view mode
        val iconSize = when (viewMode) {
            ViewMode.EXTRA_LARGE_ICONS -> 96
            ViewMode.LARGE_ICONS -> 72
            ViewMode.MEDIUM_ICONS -> 48
            ViewMode.SMALL_ICONS -> 20
            ViewMode.TILES -> 48
            ViewMode.LIST -> 24
            ViewMode.DETAILS -> 20
        }
        val dp = holder.icon.context.resources.displayMetrics.density
        holder.icon.layoutParams.width = (iconSize * dp).toInt()
        holder.icon.layoutParams.height = (iconSize * dp).toInt()
        holder.icon.requestLayout()

        holder.itemView.setOnClickListener { onItemClick(item) }
        holder.itemView.setOnLongClickListener { view ->
            onItemLongClick(item, view)
            true
        }
    }

    override fun getItemCount() = items.size

    fun updateItems(newItems: List<FileItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun getFileIcon(name: String): Int {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg", "png", "gif", "bmp", "webp" -> R.drawable.ic_file_image
            "mp4", "avi", "mkv", "mov", "wmv", "flv" -> R.drawable.ic_file_video
            "mp3", "wav", "aac", "flac", "ogg", "m4a" -> R.drawable.ic_file_audio
            "pdf" -> R.drawable.ic_file_pdf
            "doc", "docx", "txt", "rtf" -> R.drawable.ic_file_document
            "zip", "rar", "7z", "tar", "gz" -> R.drawable.ic_file_archive
            "apk" -> R.drawable.ic_file_apk
            else -> R.drawable.ic_file_generic
        }
    }

    private fun getFileType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "JPEG"
            "png" -> "PNG"
            "gif" -> "GIF"
            "mp4" -> "MP4"
            "mp3" -> "MP3"
            "pdf" -> "PDF"
            "doc", "docx" -> "DOC"
            "txt" -> "TXT"
            "zip" -> "ZIP"
            "apk" -> "APK"
            "" -> "File"
            else -> ext.uppercase()
        }
    }

    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = digitGroups.coerceIn(0, units.size - 1)
        return String.format("%.1f %s", bytes / Math.pow(1024.0, index.toDouble()), units[index])
    }

    private fun formatDate(timestamp: Long): String {
        if (timestamp <= 0) return ""
        val sdf = SimpleDateFormat("M/d/yyyy h:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}

private fun <T : View> View.findViewOrNull(id: Int): T? {
    return try { findViewById(id) } catch (_: Exception) { null }
}
