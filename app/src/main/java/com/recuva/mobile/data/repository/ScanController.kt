package com.recuva.mobile.data.repository

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/** Cooperative pause/cancel gate checked by scanners between items. */
class ScanController {
    private val paused = MutableStateFlow(false)
    val isPaused: Boolean get() = paused.value
    fun pause() { paused.value = true }
    fun resume() { paused.value = false }

    suspend fun checkpoint() {
        currentCoroutineContext().ensureActive()
        if (paused.value) paused.first { !it }
        currentCoroutineContext().ensureActive()
    }
}
