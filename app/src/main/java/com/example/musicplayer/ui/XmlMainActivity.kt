package com.example.musicplayer.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.musicplayer.R
import com.example.musicplayer.databinding.ActivityMainBinding
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class XmlMainActivity : AppCompatActivity() {
    private val vm: MainViewModel by viewModels()
    private lateinit var b: ActivityMainBinding
    private var rows: List<Pair<String, String>> = emptyList()
    private var onClick: (Int) -> Unit = {}

    private val perm = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.loadSongs()
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        b = ActivityMainBinding.inflate(layoutInflater); setContentView(b.root)
        val audio = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                    else Manifest.permission.READ_EXTERNAL_STORAGE
        perm.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(audio, Manifest.permission.POST_NOTIFICATIONS) else arrayOf(audio))

        val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = rows.size
            override fun onCreateViewHolder(p: ViewGroup, t: Int) = object : RecyclerView.ViewHolder(
                TextView(p.context).apply { setPadding(32, 24, 32, 24); layoutParams =
                    ViewGroup.LayoutParams(-1, -2) }) {}
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, i: Int) {
                (h.itemView as TextView).text = "${rows[i].first}\n${rows[i].second}"
                h.itemView.setOnClickListener { onClick(i) }
            }
        }
        b.list.layoutManager = LinearLayoutManager(this); b.list.adapter = adapter
        b.tabs.addTab(b.tabs.newTab().setText("Songs")); b.tabs.addTab(b.tabs.newTab().setText("History"))

        b.btnPlay.setOnClickListener { vm.toggle() }
        b.btnNext.setOnClickListener { vm.next() }
        b.btnPrev.setOnClickListener { vm.previous() }

        val tab = kotlinx.coroutines.flow.MutableStateFlow(0)
        b.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(t: TabLayout.Tab) { tab.value = t.position }
            override fun onTabUnselected(t: TabLayout.Tab) {}
            override fun onTabReselected(t: TabLayout.Tab) {}
        })

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { combine(tab, vm.songs, vm.history) { t, songs, hist ->
                    if (t == 0) { onClick = { vm.play(it) }; songs.map { it.title to (it.artist ?: "Unknown") } }
                    else { onClick = {}; hist.map { it.title to "${DateFormat.getDateTimeInstance().format(Date(it.lastPlayedAt))} • ${it.playCount}x" } }
                }.collect { rows = it; adapter.notifyDataSetChanged() } }
                launch { vm.isPlaying.collect { b.btnPlay.setIconResource(
                    if (it) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play) } }
            }
        }
    }
}
