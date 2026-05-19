package com.filemanager.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentUris
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.filemanager.app.databinding.FragmentFilesBinding
import java.io.File

class FilesFragment : Fragment() {

    private var _binding: FragmentFilesBinding? = null
    private val binding get() = _binding!!

    private lateinit var category: FileCategory
    private lateinit var adapter: FileAdapter
    private val fileList = mutableListOf<FileItem>()

    private lateinit var deleteRequestLauncher: ActivityResultLauncher<IntentSenderRequest>

    companion object {
        private const val ARG_CATEGORY = "category"

        fun newInstance(category: FileCategory): FilesFragment {
            val fragment = FilesFragment()
            val args = Bundle()
            args.putString(ARG_CATEGORY, category.name)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        category = FileCategory.valueOf(arguments?.getString(ARG_CATEGORY) ?: FileCategory.IMAGES.name)

        // Android 11+ ke liye delete request launcher
        deleteRequestLauncher = registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                adapter.removeItems(pendingDeleteItems)
                pendingDeleteItems.clear()
                updateEmptyState()
                Toast.makeText(context, "Files successfully delete ho gaye!", Toast.LENGTH_SHORT).show()
            }
            pendingDeleteItems.clear()
        }
    }

    private val pendingDeleteItems = mutableListOf<FileItem>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFilesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupButtons()
        loadFiles()
    }

    private fun setupRecyclerView() {
        adapter = FileAdapter(
            requireContext(),
            fileList,
            category,
            onSelectionChanged = { count ->
                if (count > 0) {
                    binding.layoutDeleteBar.visibility = View.VISIBLE
                    binding.tvSelectedCount.text = "$count file select kiye"
                } else {
                    binding.layoutDeleteBar.visibility = View.GONE
                }
            },
            onItemClick = { file ->
                // File open karo
                openFile(file)
            }
        )

        val layoutManager = if (category == FileCategory.IMAGES || category == FileCategory.VIDEOS) {
            GridLayoutManager(requireContext(), 3)
        } else {
            LinearLayoutManager(requireContext())
        }

        binding.recyclerView.layoutManager = layoutManager
        binding.recyclerView.adapter = adapter
    }

    private fun setupButtons() {
        binding.btnDelete.setOnClickListener {
            val selectedItems = adapter.getSelectedItems()
            if (selectedItems.isEmpty()) return@setOnClickListener

            AlertDialog.Builder(requireContext())
                .setTitle("Delete karo?")
                .setMessage("${selectedItems.size} files phone se permanently delete ho jayenge. Pakka?")
                .setPositiveButton("Haan, Delete karo") { _, _ ->
                    deleteFiles(selectedItems)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnSelectAll.setOnClickListener {
            adapter.selectAll()
        }

        binding.btnCancelSelection.setOnClickListener {
            adapter.clearSelection()
            binding.layoutDeleteBar.visibility = View.GONE
        }
    }

    private fun loadFiles() {
        binding.progressBar.visibility = View.VISIBLE
        fileList.clear()

        Thread {
            val files = when (category) {
                FileCategory.IMAGES -> loadMediaFiles(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                FileCategory.VIDEOS -> loadMediaFiles(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                FileCategory.PDF -> loadDocumentFiles(listOf("pdf"))
                FileCategory.DOCUMENTS -> loadDocumentFiles(listOf("doc", "docx", "txt", "xls", "xlsx", "ppt", "pptx", "odt"))
                FileCategory.APK -> loadDocumentFiles(listOf("apk"))
            }

            activity?.runOnUiThread {
                fileList.addAll(files)
                adapter.updateFiles(fileList)
                binding.progressBar.visibility = View.GONE
                updateEmptyState()
            }
        }.start()
    }

    private fun loadMediaFiles(uri: Uri): List<FileItem> {
        val files = mutableListOf<FileItem>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )

        try {
            context?.contentResolver?.query(
                uri, projection, null, null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Unknown"
                    val path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                    val size = cursor.getLong(sizeCol)
                    val date = cursor.getLong(dateCol)
                    val mime = cursor.getString(mimeCol) ?: ""

                    if (path.isNotEmpty() && File(path).exists()) {
                        files.add(FileItem(id, name, path, size, date, mime))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return files
    }

    private fun loadDocumentFiles(extensions: List<String>): List<FileItem> {
        val files = mutableListOf<FileItem>()

        // MediaStore se bhi check karo
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        )

        val extList = extensions.joinToString(" OR ") {
            "${MediaStore.Files.FileColumns.DATA} LIKE '%.${it}'"
        }

        try {
            context?.contentResolver?.query(
                uri, projection, extList, null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                addFilesFromCursor(cursor, files)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // External storage manually bhi scan karo
        scanDirectory(
            Environment.getExternalStorageDirectory(),
            extensions,
            files
        )

        return files.distinctBy { it.path }
    }

    private fun addFilesFromCursor(cursor: Cursor, files: MutableList<FileItem>) {
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
        val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
        val mimeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val name = cursor.getString(nameCol) ?: "Unknown"
            val path = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
            val size = cursor.getLong(sizeCol)
            val date = cursor.getLong(dateCol)
            val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""

            if (path.isNotEmpty() && File(path).exists()) {
                files.add(FileItem(id, name, path, size, date, mime))
            }
        }
    }

    private fun scanDirectory(dir: File, extensions: List<String>, result: MutableList<FileItem>) {
        if (!dir.exists() || !dir.canRead()) return
        if (result.size > 1000) return // Safety limit

        try {
            dir.listFiles()?.forEach { file ->
                if (file.isDirectory && !file.name.startsWith(".")) {
                    scanDirectory(file, extensions, result)
                } else if (file.isFile) {
                    val ext = file.extension.lowercase()
                    if (extensions.contains(ext)) {
                        result.add(
                            FileItem(
                                id = file.hashCode().toLong(),
                                name = file.name,
                                path = file.absolutePath,
                                size = file.length(),
                                dateModified = file.lastModified()
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun deleteFiles(items: List<FileItem>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+ - System permission dialog
            val uris = items.mapNotNull { item ->
                try {
                    when (category) {
                        FileCategory.IMAGES -> ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, item.id
                        )
                        FileCategory.VIDEOS -> ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI, item.id
                        )
                        else -> {
                            // File directly delete karo
                            val file = File(item.path)
                            if (file.exists()) file.delete()
                            null
                        }
                    }
                } catch (e: Exception) {
                    null
                }
            }

            // Documents/APKs directly delete
            val directDeleteItems = items.filter { item ->
                category == FileCategory.PDF ||
                category == FileCategory.DOCUMENTS ||
                category == FileCategory.APK
            }

            var directDeleteSuccess = 0
            directDeleteItems.forEach { item ->
                val file = File(item.path)
                if (file.exists() && file.delete()) {
                    directDeleteSuccess++
                }
            }

            if (directDeleteItems.isNotEmpty()) {
                adapter.removeItems(directDeleteItems)
                updateEmptyState()
                if (directDeleteSuccess > 0) {
                    Toast.makeText(
                        context,
                        "$directDeleteSuccess files delete ho gaye!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            // Media files ke liye system dialog
            if (uris.isNotEmpty()) {
                try {
                    val pendingIntent = MediaStore.createDeleteRequest(
                        requireContext().contentResolver,
                        uris
                    )
                    pendingDeleteItems.clear()
                    pendingDeleteItems.addAll(items.filter { item ->
                        category == FileCategory.IMAGES || category == FileCategory.VIDEOS
                    })
                    deleteRequestLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                } catch (e: Exception) {
                    Toast.makeText(context, "Delete mein problem: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            // Android 10 aur pehle
            var deletedCount = 0
            items.forEach { item ->
                try {
                    val file = File(item.path)
                    if (file.exists() && file.delete()) {
                        // MediaStore se bhi hatao
                        val deleteUri = when (category) {
                            FileCategory.IMAGES -> ContentUris.withAppendedId(
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, item.id
                            )
                            FileCategory.VIDEOS -> ContentUris.withAppendedId(
                                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, item.id
                            )
                            else -> null
                        }
                        deleteUri?.let {
                            context?.contentResolver?.delete(it, null, null)
                        }
                        deletedCount++
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            adapter.removeItems(items)
            adapter.clearSelection()
            binding.layoutDeleteBar.visibility = View.GONE
            updateEmptyState()

            Toast.makeText(
                context,
                "$deletedCount files phone se delete ho gaye!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun openFile(file: FileItem) {
        try {
            val f = File(file.path)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.provider",
                f
            )
            val mime = file.mimeType.ifEmpty {
                when (category) {
                    FileCategory.IMAGES -> "image/*"
                    FileCategory.VIDEOS -> "video/*"
                    FileCategory.PDF -> "application/pdf"
                    FileCategory.DOCUMENTS -> "*/*"
                    FileCategory.APK -> "application/vnd.android.package-archive"
                }
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Open karo"))
        } catch (e: Exception) {
            Toast.makeText(context, "File open nahi ho saki", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateEmptyState() {
        if (fileList.isEmpty() || adapter.itemCount == 0) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.recyclerView.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
        }
    }

    fun refreshFiles() {
        loadFiles()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
