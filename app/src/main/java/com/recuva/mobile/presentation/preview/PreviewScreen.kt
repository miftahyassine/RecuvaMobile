package com.recuva.mobile.presentation.preview

import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuva.mobile.data.repository.Thumbnails
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.components.EmptyState
import com.recuva.mobile.presentation.components.ScreenHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PreviewScreen(vm: MainViewModel, id: String, onBack: () -> Unit, onDetails: (String) -> Unit) {
    val files by vm.files.collectAsStateWithLifecycle()
    val file = files.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader(file?.name ?: "Preview", onBack) {
            if (file != null) IconButton(onClick = { onDetails(file.id) }) { Icon(Icons.Rounded.Info, "File details") }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                file == null -> EmptyState(Icons.Rounded.Description, "File not available", "This item is no longer in the current scan results.")
                file.uri.startsWith("root:") -> EmptyState(Icons.Rounded.Description, "Preview unavailable",
                    "Items found through the root module cannot be previewed in place. Restore it to a folder to open it.")
                else -> when (file.category) {
                    FileCategory.PHOTO -> PhotoPreview(file)
                    FileCategory.VIDEO -> VideoPreview(file)
                    FileCategory.AUDIO -> AudioPreview(file)
                    else -> if (file.extension == "pdf") PdfPreview(file)
                    else EmptyState(Icons.Rounded.Description, "No preview for ${file.extension.uppercase().ifEmpty { "this type" }}",
                        "Open the details page to see everything known about this file.")
                }
            }
        }
    }
}

@Composable
private fun PhotoPreview(file: RecoverableFile) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, file.uri) {
        value = withContext(Dispatchers.IO) {
            runCatching { Thumbnails.decodeSampled(ctx, Uri.parse(file.uri), 2048)?.asImageBitmap() }.getOrNull()
        }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val b = bmp
    if (b == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading image…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else {
        Box(
            Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 6f)
                        offset = if (scale <= 1f) Offset.Zero else offset + pan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f
                    })
                }
        ) {
            Image(
                b, null,
                Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun VideoPreview(file: RecoverableFile) {
    AndroidView(
        factory = { c ->
            VideoView(c).apply {
                val mc = MediaController(c)
                mc.setAnchorView(this)
                setMediaController(mc)
                setVideoURI(Uri.parse(file.uri))
                setOnPreparedListener { start() }
                setOnErrorListener { _, _, _ -> true }
            }
        },
        onRelease = { it.stopPlayback() },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun AudioPreview(file: RecoverableFile) {
    val ctx = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var pos by remember { mutableFloatStateOf(0f) }
    var dur by remember { mutableIntStateOf(0) }

    DisposableEffect(file.uri) {
        val mp = MediaPlayer()
        try {
            mp.setDataSource(ctx, Uri.parse(file.uri))
            mp.setOnPreparedListener { dur = it.duration; ready = true }
            mp.setOnCompletionListener { playing = false; pos = 0f }
            mp.setOnErrorListener { _, _, _ -> failed = true; true }
            mp.prepareAsync()
            player = mp
        } catch (e: Exception) {
            failed = true
        }
        onDispose { player = null; mp.release() }
    }
    LaunchedEffect(playing) {
        while (playing) {
            pos = runCatching { player?.currentPosition?.toFloat() ?: 0f }.getOrDefault(0f)
            delay(250)
        }
    }

    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (failed) {
            Text("This audio file could not be played. It may be damaged.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        } else {
            FilledIconButton(
                onClick = {
                    player?.let { p ->
                        if (playing) { p.pause(); playing = false } else { p.start(); playing = true }
                    }
                },
                enabled = ready, modifier = Modifier.size(84.dp)
            ) { Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", Modifier.size(44.dp)) }
            Spacer(Modifier.height(24.dp))
            Slider(
                value = pos.coerceAtMost(dur.toFloat().coerceAtLeast(1f)), enabled = ready,
                onValueChange = { pos = it; player?.seekTo(it.toInt()) },
                valueRange = 0f..dur.toFloat().coerceAtLeast(1f)
            )
            Text(if (ready) "Tap play to preview" else "Loading…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private class PdfHolder(private val pfd: ParcelFileDescriptor) {
    private val renderer = PdfRenderer(pfd)
    val pageCount: Int = renderer.pageCount

    @Synchronized
    fun render(index: Int, width: Int): Bitmap {
        val page = renderer.openPage(index)
        try {
            val h = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(AColor.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bmp
        } finally {
            page.close()
        }
    }

    @Synchronized
    fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}

@Composable
private fun PdfPreview(file: RecoverableFile) {
    val ctx = LocalContext.current
    val holder = remember(file.uri) {
        runCatching { PdfHolder(ctx.contentResolver.openFileDescriptor(Uri.parse(file.uri), "r")!!) }.getOrNull()
    }
    DisposableEffect(holder) { onDispose { holder?.close() } }
    if (holder == null) {
        EmptyState(Icons.Rounded.Description, "Cannot preview this PDF", "The file could not be opened as a PDF. It may be damaged or incomplete.")
    } else {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
            items((0 until holder.pageCount).toList()) { i ->
                val page by produceState<ImageBitmap?>(null, i) {
                    value = withContext(Dispatchers.IO) { runCatching { holder.render(i, 1080).asImageBitmap() }.getOrNull() }
                }
                val p = page
                if (p != null) Image(p, "Page ${i + 1}", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                else Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) { Text("Page ${i + 1}…") }
            }
        }
    }
}
