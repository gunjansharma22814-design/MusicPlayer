package com.example.musicplayer.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContent { MaterialTheme { PlayerScreen(vm) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(vm: MainViewModel) {
    val perms = buildList {
        add(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
            else Manifest.permission.READ_EXTERNAL_STORAGE)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[perms[0]] == true) vm.loadSongs()   // notification denial must NOT block playback
    }
    LaunchedEffect(Unit) { launcher.launch(perms) }

    val songs by vm.songs.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val playing by vm.isPlaying.collectAsStateWithLifecycle()
    val current by vm.currentId.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Music Player") }) },
        bottomBar = {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(vm::previous) { Icon(Icons.Default.SkipPrevious, "Previous") }
                FilledIconButton(vm::toggle) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause")
                }
                IconButton(vm::next) { Icon(Icons.Default.SkipNext, "Next") }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            TabRow(tab) {
                Tab(tab == 0, { tab = 0 }, text = { Text("Songs") })
                Tab(tab == 1, { tab = 1 }, text = { Text("History") })
            }
            if (tab == 0) {
                if (songs.isEmpty()) Text("No songs found", Modifier.padding(16.dp))
                LazyColumn { itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
                    ListItem(
                        headlineContent = { Text(s.title) },
                        supportingContent = { Text(s.artist ?: "Unknown artist") },
                        trailingContent = { if (current == s.id.toString()) Icon(Icons.Default.GraphicEq, null) },
                        modifier = Modifier.clickable { vm.play(i) })
                } }
            } else LazyColumn { itemsIndexed(history) { _, h ->
                ListItem(
                    headlineContent = { Text(h.title) },
                    supportingContent = { Text("Last: " + DateFormat.getDateTimeInstance().format(Date(h.lastPlayedAt))) },
                    trailingContent = { Text("${h.playCount}x") })
            } }
        }
    }
}
