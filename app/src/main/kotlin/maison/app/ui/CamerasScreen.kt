package maison.app.ui

import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import maison.app.HomeState
import maison.app.HomeViewModel
import maison.core.cam.Camera

@Composable
fun CamerasScreen(state: HomeState, vm: HomeViewModel, modifier: Modifier) {
    val context = LocalContext.current
    var fullscreen by remember { mutableStateOf<Camera?>(null) }
    val cloudEdge = remember { findAppLaunch(context, "cloudedge") }

    RefreshableScreen(state.loadingCameras, vm::refreshCameras, modifier) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (state.cameras.isEmpty()) {
                item {
                    Text(
                        state.camerasError ?: if (state.loadingCameras) "Chargement…" else "Aucune caméra déclarée dans go2rtc.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            // Pas de vidéo pendant le plein écran : on évite d'ouvrir deux fois le même flux.
            if (fullscreen == null) {
                items(state.cameras, key = { it.name }) { cam ->
                    Column {
                        Text(cam.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
                        RtspPlayer(
                            url = cam.sdUrl,
                            muted = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { fullscreen = cam },
                        )
                    }
                }
            }
            if (cloudEdge != null) {
                item {
                    FilledTonalButton(onClick = { context.startActivity(cloudEdge) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ouvrir l'appli CloudEdge")
                    }
                }
            }
        }
    }

    fullscreen?.let { cam ->
        Dialog(
            onDismissRequest = { fullscreen = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                RtspPlayer(url = cam.hdUrl, muted = false, modifier = Modifier.fillMaxSize())
                IconButton(onClick = { fullscreen = null }, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Fermer", tint = Color.White)
                }
                Text(cam.name, color = Color.White, modifier = Modifier.align(Alignment.TopStart).padding(24.dp))
            }
        }
    }
}

/** Lecteur vidéo RTSP (via go2rtc), en TCP pour bien passer dans Tailscale et les réseaux mobiles. */
@OptIn(UnstableApi::class)
@Composable
fun RtspPlayer(url: String, muted: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var error by remember(url) { mutableStateOf(false) }
    var attempt by remember(url) { mutableIntStateOf(0) }

    val player = remember(url, attempt) {
        ExoPlayer.Builder(context).build().apply {
            setMediaSource(
                RtspMediaSource.Factory().setForceUseRtpTcp(true).createMediaSource(MediaItem.fromUri(url)),
            )
            volume = if (muted) 0f else 1f
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(player, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) { error = true }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> player.play()
                else -> {}
            }
        }
        player.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }

    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize(),
        )
        if (error) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Flux indisponible", color = Color.White)
                TextButton(onClick = { error = false; attempt++ }) { Text("Réessayer") }
            }
        }
    }
}

/** Cherche une appli installée dont le nom contient [labelPart] et renvoie de quoi l'ouvrir. */
private fun findAppLaunch(context: Context, labelPart: String): Intent? {
    val pm = context.packageManager
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val match = pm.queryIntentActivities(main, 0)
        .firstOrNull { it.loadLabel(pm).toString().contains(labelPart, ignoreCase = true) } ?: return null
    return pm.getLaunchIntentForPackage(match.activityInfo.packageName)
}
