package com.recuva.mobile.presentation.scanner

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.components.AppCard
import com.recuva.mobile.presentation.components.GradientButton
import com.recuva.mobile.presentation.theme.Brand

@Composable
fun ScanningScreen(vm: MainViewModel, onFinished: () -> Unit) {
    val s by vm.scan.collectAsStateWithLifecycle()
    LaunchedEffect(s.finished) { if (s.finished) onFinished() }

    val inf = rememberInfiniteTransition(label = "scan")
    val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "angle")
    val track = MaterialTheme.colorScheme.surfaceVariant

    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(200.dp).alpha(if (s.paused) 0.5f else 1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 14.dp.toPx()
                val sz = Size(size.width - sw, size.height - sw)
                drawArc(track, 0f, 360f, false, Offset(sw / 2, sw / 2), sz, style = Stroke(sw))
                rotate(if (s.paused) 0f else angle) {
                    drawArc(
                        Brush.sweepGradient(listOf(Brand.blue.copy(alpha = 0f), Brand.blue, Brand.purple)),
                        0f, 270f, false, Offset(sw / 2, sw / 2), sz, style = Stroke(sw, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${s.found}", style = MaterialTheme.typography.headlineMedium)
                Text("items found", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(if (s.paused) "Paused" else "Scanning…", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            if (s.stage.isEmpty()) "Preparing…" else "Step ${s.stageIndex} of ${s.stageCount}: ${s.stage}",
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        if (s.stageIndex == 0) LinearProgressIndicator(Modifier.fillMaxWidth())
        else LinearProgressIndicator(progress = { (s.stageIndex - 0.5f) / s.stageCount }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        if (s.perCategory.isNotEmpty()) {
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    s.perCategory.entries.sortedBy { it.key.ordinal }.forEach { (k, v) ->
                        Row { Text(k.label, Modifier.weight(1f)); Text("$v") }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = vm::togglePause, modifier = Modifier.weight(1f).height(52.dp)) {
                Icon(if (s.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null)
                Text(if (s.paused) "  Resume" else "  Pause")
            }
            OutlinedButton(onClick = vm::cancelScan, modifier = Modifier.weight(1f).height(52.dp)) {
                Icon(Icons.Rounded.Stop, null); Text("  Stop")
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Stopping keeps everything found so far.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
