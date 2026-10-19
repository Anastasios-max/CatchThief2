package com.wezdragon.catchthief

import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class OpenSourceActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_open_source)

        val recyclerView = findViewById<RecyclerView>(R.id.rvOpenSourceLibraries)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val libraries = listOf(
            LibraryItem("AndroidX Jetpack Components", "Google LLC", "https://developer.android.com/jetpack"),
            LibraryItem("Kotlin Coroutines", "JetBrains", "https://kotlinlang.org/docs/coroutines-overview.html"),
            LibraryItem("Google Material Components", "Google LLC", "https://material.io/")
        )

        recyclerView.adapter = LibraryAdapter(libraries)
    }
}
