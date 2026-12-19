package com.legit.filemanager

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private var root: DocumentFile? = null
    private var current: DocumentFile? = null

    private val picker =
        registerForActivityResult(
            ActivityResultContracts.OpenDocumentTree()
        ) { uri ->
            if (uri != null) {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                root = DocumentFile.fromTreeUri(this, uri)
                current = root
                refresh()
            }
        }

    private val listener =
        Shizuku.OnRequestPermissionResultListener { code, result ->
            if (code == 42) updateStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(listener)
        buildUI()
        updateStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(listener)
        super.onDestroy()
    }

    private fun buildUI() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 24, 18, 18)
            setBackgroundColor(0xFF10131B.toInt())
        }

        val title = TextView(this).apply {
            text = "LEGIT FILE MANAGER"
            textSize = 23f
            setTextColor(-1)
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        status = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF9EE7C2.toInt())
            setPadding(0, 15, 0, 15)
        }
        layout.addView(status)

        val choose = Button(this).apply {
            text = "SELECT STORAGE"
            setOnClickListener { picker.launch(null) }
        }
        layout.addView(choose)

        val shizuku = Button(this).apply {
            text = "CONNECT SHIZUKU"
            setOnClickListener { requestShizuku() }
        }
        layout.addView(shizuku)

        val create = Button(this).apply {
            text = "CREATE NEW FOLDER"
            setOnClickListener { createFolder() }
        }
        layout.addView(create)

        val scroll = ScrollView(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(list)
        layout.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(layout)
    }

    private fun updateStatus() {
        val running = try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }

        val granted = running && try {
            Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }

        status.text = when {
            !running -> "Shizuku: Disconnected"
            granted -> "Shizuku: Connected"
            else -> "Shizuku: Permission required"
        }
    }

    private fun requestShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                toast("Start Shizuku service first")
                return
            }

            if (Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED) {
                toast("Permission already granted")
            } else {
                Shizuku.requestPermission(42)
            }
        } catch (e: Exception) {
            toast("Shizuku error: ${e.message}")
        }

        updateStatus()
    }

    private fun refresh() {
        list.removeAllViews()
        val folder = current ?: return

        folder.listFiles()
            .sortedBy { !it.isDirectory }
            .forEach { file ->

                val item = TextView(this).apply {
                    text = (if (file.isDirectory) "📁 " else "📄 ") +
                        (file.name ?: "Unknown")
                    textSize = 16f
                    setTextColor(-1)
                    setPadding(12, 18, 12, 18)
                    setOnClickListener {
                        if (file.isDirectory) {
                            current = file
                            refresh()
                        } else {
                            fileActions(file)
                        }
                    }
                }

                list.addView(item)
            }

        updateStatus()
    }

    private fun createFolder() {
        val folder = current ?: run {
            toast("Select storage first")
            return
        }

        val input = EditText(this)
        input.hint = "Folder name"

        AlertDialog.Builder(this)
            .setTitle("Create folder")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty() &&
                    !name.contains("/")) {
                    if (folder.createDirectory(name) != null) {
                        toast("Folder created")
                        refresh()
                    } else {
                        toast("Creation failed")
                    }
                }
            }.show()
    }

    private fun fileActions(file: DocumentFile) {
        val options = arrayOf("Open", "Rename", "Delete")

        AlertDialog.Builder(this)
            .setTitle(file.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openFile(file)
                    1 -> renameFile(file)
                    2 -> deleteFile(file)
                }
            }.show()
    }

    private fun openFile(file: DocumentFile) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(file.uri, file.type ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            toast("Cannot open file")
        }
    }

    private fun renameFile(file: DocumentFile) {
        val input = EditText(this)
        input.setText(file.name ?: "")

        AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                if (file.renameTo(input.text.toString())) {
                    refresh()
                    toast("Renamed")
                } else {
                    toast("Rename failed")
                }
            }.show()
    }

    private fun deleteFile(file: DocumentFile) {
        AlertDialog.Builder(this)
            .setMessage("Delete this file?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                if (file.delete()) {
                    refresh()
                    toast("Deleted")
                } else {
                    toast("Delete failed")
                }
            }.show()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
