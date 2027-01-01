package com.fileseeker.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var rootDir: File
    private lateinit var currentDir: File
    private lateinit var adapter: EntryAdapter
    private var query = ""
    private var typeFilter = ""
    private var dateFilter = ""
    private var sizeFilter = ""
    private var sort = "fecha"
    private var trashMode = false
    private val trashDir by lazy { File(filesDir, "papelera").apply { mkdirs() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        val dark = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("dark", true)
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO,
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        rootDir = Environment.getExternalStorageDirectory()
        currentDir = rootDir
        adapter = EntryAdapter(
            onOpen = { openEntry(it) },
            onLong = { entry -> showActions(entry) },
        )
        findViewById<RecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
        findViewById<Button>(R.id.theme).setOnClickListener { toggleTheme() }
        findViewById<Button>(R.id.up).setOnClickListener { goUp() }
        findViewById<Button>(R.id.filters).setOnClickListener { showFilters() }
        findViewById<Button>(R.id.sort).setOnClickListener { showSort() }
        findViewById<Button>(R.id.tabExplore).setOnClickListener {
            trashMode = false
            refresh()
        }
        findViewById<Button>(R.id.tabTrash).setOnClickListener {
            trashMode = true
            refresh()
        }
        findViewById<EditText>(R.id.search).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString().orEmpty()
                refresh()
            }
        })
        ensureAccess()
    }

    override fun onResume() {
        super.onResume()
        if (hasAccess()) refresh()
    }

    private fun ensureAccess() {
        if (hasAccess()) {
            refresh()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            AlertDialog.Builder(this)
                .setTitle("Acceso a los archivos")
                .setMessage("FileSeeker necesita permiso para leer el almacenamiento del teléfono.")
                .setPositiveButton("Permitir") { _, _ ->
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:$packageName"),
                        ),
                    )
                }
                .setNegativeButton("Ahora no", null)
                .show()
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 7)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) refresh()
    }

    private fun hasAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun refresh() {
        val items = if (trashMode) trashItems() else visibleItems()
        adapter.submit(items)
        findViewById<TextView>(R.id.location).text =
            if (trashMode) "Papelera" else currentDir.absolutePath.removePrefix(rootDir.absolutePath).ifBlank { "Almacenamiento interno" }
        findViewById<TextView>(R.id.summary).text = "${items.size} elementos"
        findViewById<Button>(R.id.up).visibility = if (!trashMode && currentDir != rootDir) View.VISIBLE else View.GONE
    }

    private fun visibleItems(): List<File> {
        val searching = query.isNotBlank() || typeFilter.isNotBlank() || dateFilter.isNotBlank() || sizeFilter.isNotBlank()
        val source = if (searching) currentDir.walkTopDown().maxDepth(6).filter { it != currentDir }.toList() else currentDir.listFiles()?.toList().orEmpty()
        return source
            .filter { file ->
                if (query.isNotBlank() && !file.name.contains(query, ignoreCase = true)) return@filter false
                if (file.isDirectory) return@filter !searching || query.isNotBlank() && typeFilter.isBlank() && dateFilter.isBlank() && sizeFilter.isBlank()
                matchesType(file) && matchesDate(file) && matchesSize(file)
            }
            .sortedWith(compare())
    }

    private fun trashItems(): List<File> = trashDir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()

    private fun compare(): Comparator<File> {
        return when (sort) {
            "nombre" -> compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) }
            "tamano" -> compareBy<File> { !it.isDirectory }.thenByDescending { it.length() }
            else -> compareBy<File> { !it.isDirectory }.thenByDescending { it.lastModified() }
        }
    }

    private fun matchesType(file: File): Boolean {
        if (typeFilter.isBlank()) return true
        return kind(file) == typeFilter
    }

    private fun matchesDate(file: File): Boolean {
        if (dateFilter.isBlank()) return true
        val days = ((System.currentTimeMillis() - file.lastModified()) / 86_400_000L).toInt()
        return when (dateFilter) {
            "hoy" -> days == 0
            "7d" -> days <= 7
            "30d" -> days <= 30
            else -> SimpleDateFormat("yyyy", Locale.US).format(Date(file.lastModified())) ==
                SimpleDateFormat("yyyy", Locale.US).format(Date())
        }
    }

    private fun matchesSize(file: File): Boolean {
        if (sizeFilter.isBlank()) return true
        val mb = file.length() / (1024.0 * 1024.0)
        return when (sizeFilter) {
            "s" -> mb < 1
            "m" -> mb >= 1 && mb < 10
            "l" -> mb >= 10 && mb < 100
            else -> mb >= 100
        }
    }

    private fun openEntry(file: File) {
        if (trashMode) {
            restore(file)
            return
        }
        if (file.isDirectory) {
            currentDir = file
            refresh()
            return
        }
        if (kind(file) == "video" || kind(file) == "audio") {
            startActivity(Intent(this, PlayerActivity::class.java).putExtra(PlayerActivity.EXTRA_PATH, file.absolutePath))
            return
        }
        val uri = FileProvider.getUriForFile(this, "com.fileseeker.app.files", file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime(file)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (intent.resolveActivity(packageManager) != null) startActivity(intent)
        else Toast.makeText(this, "No hay una app para abrir este archivo", Toast.LENGTH_SHORT).show()
    }

    private fun showActions(file: File) {
        if (trashMode) {
            AlertDialog.Builder(this)
                .setTitle(file.name)
                .setItems(arrayOf("Restaurar", "Eliminar para siempre")) { _, which ->
                    if (which == 0) restore(file) else {
                        file.delete()
                        refresh()
                    }
                }
                .show()
            return
        }
        val options = mutableListOf("Abrir", "Compartir", "Mover a la papelera")
        AlertDialog.Builder(this)
            .setTitle(file.name)
            .setItems(options.toTypedArray()) { _, which ->
                when (which) {
                    0 -> openEntry(file)
                    1 -> share(file)
                    2 -> moveToTrash(file)
                }
            }
            .show()
    }

    private fun share(file: File) {
        if (file.isDirectory) {
            Toast.makeText(this, "Elige un archivo para compartir", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(this, "com.fileseeker.app.files", file)
        val intent = Intent(Intent.ACTION_SEND).setType(mime(file)).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(intent, "Compartir"))
    }

    private fun moveToTrash(file: File) {
        val target = File(trashDir, "${System.currentTimeMillis()}_${file.name}")
        if (file.renameTo(target)) {
            File(trashDir, "${target.name}.origen").writeText(file.absolutePath)
            refresh()
        } else {
            Toast.makeText(this, "No se pudo mover a la papelera", Toast.LENGTH_SHORT).show()
        }
    }

    private fun restore(file: File) {
        if (file.name.endsWith(".origen")) return
        val origin = File(trashDir, "${file.name}.origen")
        val destination = File(if (origin.exists()) origin.readText() else File(rootDir, file.name.substringAfter("_")).absolutePath)
        destination.parentFile?.mkdirs()
        if (file.renameTo(destination)) {
            origin.delete()
            refresh()
        } else {
            Toast.makeText(this, "No se pudo restaurar", Toast.LENGTH_SHORT).show()
        }
    }

    private fun goUp() {
        val parent = currentDir.parentFile
        if (parent != null && currentDir != rootDir) {
            currentDir = if (parent.absolutePath.length < rootDir.absolutePath.length) rootDir else parent
            refresh()
        }
    }

    private fun showFilters() {
        val labels = arrayOf("Imágenes", "Vídeos", "Audio", "Documentos", "Hoy", "7 días", "30 días", "Menos de 1 MB", "Limpiar filtros")
        AlertDialog.Builder(this)
            .setTitle("Filtros")
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> typeFilter = "imagen"
                    1 -> typeFilter = "video"
                    2 -> typeFilter = "audio"
                    3 -> typeFilter = "documento"
                    4 -> dateFilter = "hoy"
                    5 -> dateFilter = "7d"
                    6 -> dateFilter = "30d"
                    7 -> sizeFilter = "s"
                    else -> {
                        typeFilter = ""
                        dateFilter = ""
                        sizeFilter = ""
                    }
                }
                refresh()
            }
            .show()
    }

    private fun showSort() {
        AlertDialog.Builder(this)
            .setTitle("Ordenar")
            .setItems(arrayOf("Nombre", "Fecha", "Tamaño")) { _, which ->
                sort = listOf("nombre", "fecha", "tamano")[which]
                refresh()
            }
            .show()
    }

    private fun toggleTheme() {
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        val dark = !prefs.getBoolean("dark", true)
        prefs.edit().putBoolean("dark", dark).apply()
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO,
        )
    }

    companion object {
        fun kind(file: File): String {
            val ext = file.extension.lowercase(Locale.US)
            return when (ext) {
                "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> "imagen"
                "mp4", "mkv", "avi", "mov", "webm", "3gp", "wmv", "flv", "m4v", "ts" -> "video"
                "mp3", "wav", "ogg", "opus", "m4a", "aac", "flac", "wma", "amr" -> "audio"
                "pdf", "txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv" -> "documento"
                else -> "otro"
            }
        }

        fun mime(file: File): String {
            return when (kind(file)) {
                "imagen" -> "image/*"
                "video" -> "video/*"
                "audio" -> "audio/*"
                else -> "*/*"
            }
        }
    }
}

private class EntryAdapter(
    val onOpen: (File) -> Unit,
    val onLong: (File) -> Unit,
) : RecyclerView.Adapter<EntryAdapter.Holder>() {
    private val items = mutableListOf<File>()

    fun submit(next: List<File>) {
        items.clear()
        items.addAll(next)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_entry, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val file = items[position]
        holder.badge.text = if (file.isDirectory) "DIR" else file.extension.uppercase(Locale.US).ifBlank { "FILE" }.take(4)
        holder.name.text = file.name
        holder.meta.text = if (file.isDirectory) "Carpeta" else "${file.length() / 1024} KB"
        holder.itemView.setOnClickListener { onOpen(file) }
        holder.itemView.setOnLongClickListener {
            onLong(file)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val badge: TextView = view.findViewById(R.id.badge)
        val name: TextView = view.findViewById(R.id.name)
        val meta: TextView = view.findViewById(R.id.meta)
    }
}
