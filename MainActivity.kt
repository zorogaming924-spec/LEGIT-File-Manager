package com.legit.filemanager

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private var tree: DocumentFile? = null
    private var current: DocumentFile? = null

    private val chooseFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                tree = DocumentFile.fromTreeUri(this, uri)
                current = tree
                refresh()
            } catch (e: Exception) {
                toast("Folder access save nahi hua: ${e.message}")
            }
        }
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == 42) updateStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        Shizuku.addRequestPermissionResultListener(permissionListener)
        updateStatus()
        refresh()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 16)
            setBackgroundColor(0xFF10131B.toInt())
        }
        val title = TextView(this).apply {
            text = "LEGIT FILE MANAGER"
            textSize = 23f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER_VERTICAL
        }
        root.addView(title)
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF9EE7C2.toInt())
            setPadding(0, 12, 0, 12)
        }
        root.addView(status)
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(makeButton("Choose storage") { chooseFolder.launch(null) }, weightParams())
        buttons.addView(makeButton("Shizuku") { requestShizuku() }, weightParams())
        root.addView(buttons)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(makeButton("New folder") { createFolder() }, weightParams())
        actions.addView(makeButton("Back") { goBack() }, weightParams())
        root.addView(actions)
        val hint = TextView(this).apply {
            text = "Pehle Choose storage dabakar folder access select karein."
            textSize = 12f
            setTextColor(0xFFB9C1D0.toInt())
            setPadding(0, 12, 0, 12)
        }
        root.addView(hint)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun weightParams() = LinearLayout.LayoutParams(0, 48, 1f).apply {
        setMargins(4, 4, 4, 4)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply { text = label; setOnClickListener { action() } }

    private fun updateStatus() {
        val running = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = running && try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) { false }
        status.text = when {
            !running -> "Shizuku: Not running  |  Storage: SAF folder access"
            granted -> "Shizuku: Connected + permission granted"
            else -> "Shizuku: Running, permission not granted"
        }
    }

    private fun requestShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                toast("Pehle Shizuku app mein service start karein.")
                updateStatus()
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast("Shizuku permission pehle se granted hai.")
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
        val folder = current
        if (folder == null) {
            addMessage("Storage select nahi hua.")
            updateStatus()
            return
        }
        val parent = folder.parentFile
        if (folder.uri != tree?.uri) {
            addItem("⬅  .. (Parent folder)") { current = parent ?: tree; refresh() }
        }
        val children = try { folder.listFiles().sortedWith(compareBy<DocumentFile> { !it.isDirectory }.thenBy { it.name?.lowercase() ?: "" }) }
        catch (e: Exception) { addMessage("Folder read nahi ho saka: ${e.message}"); emptyList() }
        if (children.isEmpty()) addMessage("Yeh folder khaali hai.")
        children.forEach { file ->
            val icon = if (file.isDirectory) "📁" else "📄"
            val name = file.name ?: "Unnamed"
            addItem("$icon  $name") {
                if (file.isDirectory) {
                    current = file
                    refresh()
                } else {
                    showFileActions(file)
                }
            }
            if (!file.isDirectory) {
                val meta = TextView(this).apply {
                    text = "      ${file.type ?: "Unknown type"}"
                    textSize = 11f
                    setTextColor(0xFF8792A5.toInt())
                    setPadding(8, 0, 8, 8)
                }
                list.addView(meta)
            }
        }
        updateStatus()
    }

    private fun addItem(label: String, action: () -> Unit) {
        val row = TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(12, 15, 12, 15)
            setBackgroundColor(0xFF1B2230.toInt())
            setOnClickListener { action() }
        }
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, 3, 0, 3)
        list.addView(row, lp)
    }

    private fun addMessage(message: String) {
        val tv = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(0xFFB9C1D0.toInt())
            setPadding(12, 18, 12, 18)
        }
        list.addView(tv)
    }

    private fun createFolder() {
        val folder = current ?: run { toast("Pehle storage choose karein."); return }
        val input = EditText(this).apply { hint = "Folder name" }
        AlertDialog.Builder(this)
            .setTitle("New folder")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isBlank() || name.contains("/")) toast("Valid folder name dein.")
                else if (folder.createDirectory(name) != null) { toast("Folder created"); refresh() }
                else toast("Folder create nahi hua.")
            }.show()
    }

    private fun showFileActions(file: DocumentFile) {
        val options = arrayOf("Open", "Rename", "Delete")
        AlertDialog.Builder(this).setTitle(file.name).setItems(options) { _, which ->
            when (which) {
                0 -> openFile(file)
                1 -> renameFile(file)
                2 -> AlertDialog.Builder(this).setMessage("Kya aap is file ko delete karna chahte hain?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete") { _, _ ->
                        if (file.delete()) { toast("Deleted"); refresh() } else toast("Delete failed")
                    }.show()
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
        } catch (_: Exception) { toast("Is file ko open karne wala app nahi mila.") }
    }

    private fun renameFile(file: DocumentFile) {
        val input = EditText(this).apply { setText(file.name ?: "") }
        AlertDialog.Builder(this).setTitle("Rename").setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotBlank() && file.renameTo(name)) { toast("Renamed"); refresh() }
                else toast("Rename failed")
            }.show()
    }

    private fun goBack() {
        val f = current ?: return
        if (f.uri == tree?.uri) return
        current = f.parentFile ?: tree
        refresh()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
