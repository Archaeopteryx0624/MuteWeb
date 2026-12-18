package dev.archaeopteryx.muteweb

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class FilesActivity : AppCompatActivity() {
    private lateinit var list: ListView
    private lateinit var title: TextView
    private var dir: File = Environment.getExternalStorageDirectory()
    private var entries: List<File?> = emptyList()
    private val video = setOf("mp4", "mkv", "webm", "3gp", "avi", "mov", "m4v", "ts")
    private val image = setOf("jpg", "jpeg", "png", "gif", "webp")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        title = TextView(this).apply { setPadding(24, 24, 24, 24); textSize = 14f }
        list = ListView(this)
        root.addView(title); root.addView(list)
        setContentView(root)
        list.setOnItemClickListener { _, _, i, _ ->
            val f = entries[i]
            if (f == null) { dir.parentFile?.let { dir = it; reload() } }
            else if (f.isDirectory) { dir = f; reload() }
            else when (f.extension.lowercase()) {
                in video, in image -> startActivity(Intent(this, PlayerActivity::class.java).putExtra("path", f.absolutePath))
                else -> Toast.makeText(this, "Not a video or image", Toast.LENGTH_SHORT).show()
            }
        }
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 1)
        } else reload()
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r); reload()
    }

    private fun reload() {
        title.text = dir.absolutePath
        val kids = (dir.listFiles() ?: emptyArray())
            .sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
        entries = listOf<File?>(null) + kids
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1,
            entries.map { if (it == null) ".." else if (it.isDirectory) it.name + "/" else it.name })
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val parent = dir.parentFile
        if (parent != null && dir != Environment.getExternalStorageDirectory()) { dir = parent; reload() }
        else super.onBackPressed()
    }
}
