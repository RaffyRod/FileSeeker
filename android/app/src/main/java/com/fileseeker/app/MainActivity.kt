package com.fileseeker.app

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var rootDir: File
    private lateinit var currentDir: File
    private lateinit var adapter: EntryAdapter
    private lateinit var trash: TrashStore
    private var query = BrowseQuery()
    private var trashMode = false
    private var refreshId = 0
    private val searchHandler = Handler(Looper.getMainLooper())
    private val searchRefresh = Runnable { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeStore.applySaved(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ScreenInsets.apply(findViewById(R.id.root), (16 * resources.displayMetrics.density).toInt())
        rootDir = Environment.getExternalStorageDirectory()
        currentDir = rootDir
        trash = TrashStore(File(filesDir, "papelera").apply { mkdirs() }, rootDir)
        adapter =
            EntryAdapter(
                onOpen = { openEntry(it) },
                onLong = { entry -> showActions(entry) },
                onActions = { entry -> showActions(entry) },
                onShare = { entry -> share(entry) },
            )
        findViewById<RecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
        findViewById<Button>(R.id.theme).setOnClickListener { ThemeStore.toggle(this) }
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
        findViewById<Button>(R.id.emptyTrash).setOnClickListener { confirmEmptyTrash() }
        findViewById<EditText>(R.id.search)
            .addTextChangedListener(
                object : TextWatcher {
                    override fun beforeTextChanged(
                        s: CharSequence?,
                        start: Int,
                        count: Int,
                        after: Int,
                    ) = Unit

                    override fun onTextChanged(
                        s: CharSequence?,
                        start: Int,
                        before: Int,
                        count: Int,
                    ) = Unit

                    override fun afterTextChanged(s: Editable?) {
                        query = query.copy(text = s?.toString().orEmpty())
                        searchHandler.removeCallbacks(searchRefresh)
                        searchHandler.postDelayed(searchRefresh, 300)
                    }
                },
            )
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

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) refresh()
    }

    private fun hasAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    override fun onDestroy() {
        searchHandler.removeCallbacks(searchRefresh)
        refreshId += 1
        super.onDestroy()
    }

    private fun refresh() {
        searchHandler.removeCallbacks(searchRefresh)
        val id = refreshId + 1
        refreshId = id
        val trashModeNow = trashMode
        val directory = currentDir
        val activeQuery = query
        findViewById<TextView>(R.id.location).text =
            if (trashModeNow) {
                "Papelera"
            } else {
                directory.absolutePath.removePrefix(rootDir.absolutePath).ifBlank {
                    "Almacenamiento interno"
                }
            }
        findViewById<TextView>(R.id.summary).text = "Buscando…"
        findViewById<Button>(R.id.emptyTrash).visibility =
            if (trashModeNow) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.filters).visibility =
            if (trashModeNow) View.GONE else View.VISIBLE
        findViewById<Button>(R.id.sort).visibility = if (trashModeNow) View.GONE else View.VISIBLE
        findViewById<Button>(R.id.up).visibility =
            if (!trashModeNow && directory != rootDir) View.VISIBLE else View.GONE
        styleTab(findViewById(R.id.tabExplore), !trashModeNow)
        styleTab(findViewById(R.id.tabTrash), trashModeNow)
        Thread {
            val items =
                if (trashModeNow) {
                    trash.items().filter { file ->
                        activeQuery.text.isBlank() ||
                            trash.originalName(file).contains(activeQuery.text, ignoreCase = true)
                    }
                } else {
                    FileCatalog.visible(directory, activeQuery)
                }
            val trashEmpty = trashModeNow && trash.items().isEmpty()
            runOnUiThread {
                if (id != refreshId || isDestroyed) return@runOnUiThread
                adapter.trashNames = trashModeNow
                adapter.submit(items)
                findViewById<TextView>(R.id.summary).text =
                    if (trashEmpty) {
                        "La papelera está vacía"
                    } else {
                        "${items.size} elementos"
                    }
            }
        }
            .start()
    }

    private fun styleTab(button: Button, active: Boolean) {
        val background = if (active) R.color.accent else R.color.glass
        val text = if (active) R.color.accent_ink else R.color.ink
        button.backgroundTintList = ColorStateList.valueOf(getColor(background))
        button.setTextColor(getColor(text))
    }

    private fun openEntry(file: File) {
        if (trashMode) {
            showActions(file)
            return
        }
        if (file.isDirectory) {
            currentDir = file
            refresh()
            return
        }
        if (FileTypes.isPlayable(file)) {
            startActivity(
                Intent(this, PlayerActivity::class.java)
                    .putExtra(PlayerActivity.EXTRA_PATH, file.absolutePath),
            )
            return
        }
        val uri = FileProvider.getUriForFile(this, "com.fileseeker.app.files", file)
        val intent =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, FileTypes.mime(file))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "No hay una app para abrir este archivo", Toast.LENGTH_SHORT)
                .show()
        }
    }

    private fun showActions(file: File) {
        val title = adapter.displayName(file)
        if (trashMode) {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(arrayOf("Restaurar", "Eliminar para siempre")) { _, which ->
                    if (which == 0) {
                        restore(file)
                    } else {
                        if (!trash.deleteForever(file)) {
                            Toast.makeText(
                                    this,
                                    "No se pudo eliminar",
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                        refresh()
                    }
                }
                .show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(arrayOf("Abrir", "Compartir", "Mover a la papelera")) { _, which ->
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
        val intent =
            Intent(Intent.ACTION_SEND)
                .setType(FileTypes.mime(file))
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        intent.clipData = ClipData.newUri(contentResolver, adapter.displayName(file), uri)
        val chooser = Intent.createChooser(intent, "Compartir")
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(chooser)
    }

    private fun moveToTrash(file: File) {
        if (trash.move(file)) {
            refresh()
        } else {
            Toast.makeText(this, "No se pudo mover a la papelera", Toast.LENGTH_SHORT).show()
        }
    }

    private fun restore(file: File) {
        if (trash.restore(file)) {
            refresh()
        } else if (!file.name.endsWith(".origen")) {
            Toast.makeText(this, "No se pudo restaurar", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmEmptyTrash() {
        if (trash.items().isEmpty()) {
            Toast.makeText(this, "La papelera está vacía", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Vaciar papelera")
            .setMessage("Esto borra para siempre los archivos de la papelera.")
            .setPositiveButton("Borrar") { _, _ ->
                if (!trash.empty()) {
                    Toast.makeText(this, "No se pudo vaciar la papelera", Toast.LENGTH_SHORT).show()
                }
                refresh()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun goUp() {
        val parent = currentDir.parentFile
        if (parent != null && currentDir != rootDir) {
            currentDir =
                if (parent.absolutePath.length < rootDir.absolutePath.length) rootDir else parent
            refresh()
        }
    }

    private fun showFilters() {
        val labels =
            arrayOf(
                "Imágenes",
                "Vídeos",
                "Audio",
                "Documentos",
                "Hoy",
                "7 días",
                "30 días",
                "Menos de 1 MB",
                "Limpiar filtros",
            )
        AlertDialog.Builder(this)
            .setTitle("Filtros")
            .setItems(labels) { _, which ->
                query =
                    when (which) {
                        0 -> query.copy(type = "imagen", date = "", size = "")
                        1 -> query.copy(type = "video", date = "", size = "")
                        2 -> query.copy(type = "audio", date = "", size = "")
                        3 -> query.copy(type = "documento", date = "", size = "")
                        4 -> query.copy(type = "", date = "hoy", size = "")
                        5 -> query.copy(type = "", date = "7d", size = "")
                        6 -> query.copy(type = "", date = "30d", size = "")
                        7 -> query.copy(type = "", date = "", size = "s")
                        else -> query.copy(type = "", date = "", size = "")
                    }
                refresh()
            }
            .show()
    }

    private fun showSort() {
        AlertDialog.Builder(this)
            .setTitle("Ordenar")
            .setItems(arrayOf("Nombre", "Fecha", "Tamaño")) { _, which ->
                query = query.copy(sort = listOf("nombre", "fecha", "tamano")[which])
                refresh()
            }
            .show()
    }
}
