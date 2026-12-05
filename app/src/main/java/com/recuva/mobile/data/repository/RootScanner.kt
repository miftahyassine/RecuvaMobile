package com.recuva.mobile.data.repository

import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.model.RecoverySource
import com.recuva.mobile.domain.usecase.ConfidenceEvaluator
import com.recuva.mobile.domain.usecase.FileClassifier
import com.recuva.mobile.domain.usecase.FileIds
import com.recuva.mobile.domain.usecase.MagicBytes
import java.io.IOException
import java.io.OutputStream

/**
 * Thin wrapper around `su`. Used only when the user explicitly enables the optional root module.
 * NOTE: this reads *existing* files in trash locations that scoped storage hides. It does NOT carve raw
 * blocks of the flash storage; modern Android file systems (F2FS/ext4 + FBE + TRIM) make that unreliable.
 */
object RootShell {
    fun quote(s: String) = "'" + s.replace("'", "'\\''") + "'"

    fun isAvailable(): Boolean = try {
        val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor() == 0 && out.contains("uid=0")
    } catch (e: Exception) {
        false
    }

    fun lines(cmd: String): List<String> = try {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readLines()
        p.waitFor()
        out
    } catch (e: Exception) {
        emptyList()
    }

    fun header(path: String, n: Int = 16): ByteArray? = try {
        val p = ProcessBuilder("su", "-c", "head -c $n ${quote(path)}").start()
        val buf = ByteArray(n)
        var read = 0
        p.inputStream.use { s ->
            while (read < n) {
                val r = s.read(buf, read, n - read)
                if (r < 0) break
                read += r
            }
        }
        p.destroy()
        buf.copyOf(read)
    } catch (e: Exception) {
        null
    }

    fun copyTo(path: String, out: OutputStream): Long {
        val p = ProcessBuilder("su", "-c", "cat ${quote(path)}").start()
        val n = p.inputStream.use { it.copyTo(out) }
        if (p.waitFor() != 0) throw IOException("Root read failed for $path")
        return n
    }
}

class RootScanner {
    private val maxItems = 300

    suspend fun scan(ctl: ScanController, onFile: (RecoverableFile) -> Unit) {
        val cmd = """find /data/media/0 -path /data/media/0/Android -prune -o -type f \( -name '.trashed-*' -o -ipath '*/.trash/*' -o -ipath '*/.trashbin/*' -o -ipath '*/.recycle*/*' -o -ipath '*/lost.dir/*' \) -print 2>/dev/null"""
        val paths = RootShell.lines(cmd)
            .filter { it.startsWith("/data/media") && !it.endsWith("/.nomedia") }
            .take(maxItems)
        for (path in paths) {
            ctl.checkpoint()
            val name = FileClassifier.displayNameOf(path.substringAfterLast('/'))
            val ext = FileClassifier.extensionOf(name)
            val mime = FileClassifier.mimeFor(ext)
            val size = RootShell.lines("stat -c %s ${RootShell.quote(path)}").firstOrNull()?.trim()?.toLongOrNull() ?: 0L
            val header = RootShell.header(path)
            val sig = header?.let { MagicBytes.matches(ext, it) }
            val a = ConfidenceEvaluator.evaluate(RecoverySource.ROOT_ACCESS, size, header != null, sig)
            val uri = "root:$path"
            onFile(
                RecoverableFile(
                    id = FileIds.make(RecoverySource.ROOT_ACCESS, uri), name = name, extension = ext, uri = uri,
                    originalPath = null, foundAt = path, mimeType = mime, sizeBytes = size,
                    category = FileClassifier.categoryOf(name, mime), source = RecoverySource.ROOT_ACCESS,
                    confidence = a.confidence, evidence = a.evidence, modifiedAtMs = null, expiresAtMs = null
                )
            )
        }
    }
}
