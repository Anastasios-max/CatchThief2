package com.wezdragon.catchthief

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class OpenSourceActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_open_source)

        findViewById<View>(R.id.btnBackOpenSource)?.setOnClickListener {
            finish()
        }

        val recyclerView = findViewById<RecyclerView>(R.id.rvOpenSourceLibraries)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val libraries = listOf(
            LibraryItem(
                name = "AndroidX Jetpack Components",
                author = "Google LLC",
                url = "https://developer.android.com/jetpack"
            ),
            LibraryItem(
                name = "Kotlin Coroutines",
                author = "JetBrains",
                url = "https://kotlinlang.org/docs/coroutines-overview.html"
            ),
            LibraryItem(
                name = "Google Material Components",
                author = "Google LLC",
                url = "https://material.io/"
            )
        )

        recyclerView.adapter = LibraryAdapter(libraries) { item ->
            openUrlSafely(item.url)
        }
    }

    private fun openUrlSafely(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "No browser found to open link.", Toast.LENGTH_SHORT).show()
        }
    }
}