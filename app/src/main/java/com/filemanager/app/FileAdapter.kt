package com.filemanager.app

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.io.File

class FileAdapter(
    private val context: Context,
    private var files: MutableList<FileItem>,
    private val category: FileCategory,
    private val onSelectionChanged: (Int) -> Unit,
    private val onItemClick: (FileItem) -> Unit
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {

    private var isSelectionMode = false

    inner class FileViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val thumbnail: ImageView = view.findViewById(R.id.ivThumbnail)
        val fileName: TextView = view.findViewById(R.id.tvFileName)
        val fileSize: TextView = view.findViewById(R.id.tvFileSize)
        val checkOverlay: View = view.findViewById(R.id.viewCheckOverlay)
        val checkIcon: ImageView = view.findViewById(R.id.ivCheck)
        val cardView: CardView = view.findViewById(R.id.cardView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val layoutId = if (category == FileCategory.IMAGES || category == FileCategory.VIDEOS) {
            R.layout.item_file_grid
        } else {
            R.layout.item_file_list
        }
        val view = LayoutInflater.from(context).inflate(layoutId, parent, false)
        return FileViewHolder(view)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val item = files[position]

        holder.fileName.text = item.name
        holder.fileSize.text = item.getFormattedSize()

        // Thumbnail load karo
        when (category) {
            FileCategory.IMAGES -> {
                Glide.with(context)
                    .load(File(item.path))
                    .centerCrop()
                    .placeholder(R.drawable.ic_image)
                    .into(holder.thumbnail)
            }
            FileCategory.VIDEOS -> {
                Glide.with(context)
                    .load(File(item.path))
                    .centerCrop()
                    .placeholder(R.drawable.ic_video)
                    .into(holder.thumbnail)
            }
            FileCategory.PDF -> holder.thumbnail.setImageResource(R.drawable.ic_pdf)
            FileCategory.DOCUMENTS -> holder.thumbnail.setImageResource(R.drawable.ic_document)
            FileCategory.APK -> {
                try {
                    val pm = context.packageManager
                    val packageInfo = pm.getPackageArchiveInfo(item.path, 0)
                    packageInfo?.applicationInfo?.let { appInfo ->
                        appInfo.sourceDir = item.path
                        appInfo.publicSourceDir = item.path
                        val icon = appInfo.loadIcon(pm)
                        holder.thumbnail.setImageDrawable(icon)
                    } ?: holder.thumbnail.setImageResource(R.drawable.ic_apk)
                } catch (e: Exception) {
                    holder.thumbnail.setImageResource(R.drawable.ic_apk)
                }
            }
        }

        // Selection state
        if (item.isSelected) {
            holder.checkOverlay.visibility = View.VISIBLE
            holder.checkIcon.visibility = View.VISIBLE
            holder.cardView.setCardBackgroundColor(Color.parseColor("#334CAF50"))
        } else {
            holder.checkOverlay.visibility = View.GONE
            holder.checkIcon.visibility = View.GONE
            holder.cardView.setCardBackgroundColor(Color.WHITE)
        }

        // Click listener
        holder.itemView.setOnClickListener {
            if (isSelectionMode) {
                toggleSelection(position)
            } else {
                onItemClick(item)
            }
        }

        // Long press se selection mode
        holder.itemView.setOnLongClickListener {
            if (!isSelectionMode) {
                isSelectionMode = true
            }
            toggleSelection(position)
            true
        }
    }

    private fun toggleSelection(position: Int) {
        files[position].isSelected = !files[position].isSelected
        notifyItemChanged(position)

        val selectedCount = files.count { it.isSelected }
        if (selectedCount == 0) {
            isSelectionMode = false
        }
        onSelectionChanged(selectedCount)
    }

    fun getSelectedItems(): List<FileItem> = files.filter { it.isSelected }

    fun selectAll() {
        isSelectionMode = true
        files.forEach { it.isSelected = true }
        notifyDataSetChanged()
        onSelectionChanged(files.size)
    }

    fun clearSelection() {
        isSelectionMode = false
        files.forEach { it.isSelected = false }
        notifyDataSetChanged()
        onSelectionChanged(0)
    }

    fun removeItems(items: List<FileItem>) {
        items.forEach { files.remove(it) }
        notifyDataSetChanged()
    }

    fun updateFiles(newFiles: List<FileItem>) {
        files.clear()
        files.addAll(newFiles)
        isSelectionMode = false
        notifyDataSetChanged()
    }

    override fun getItemCount() = files.size
}
