package com.recuva.mobile.data.local

import android.content.Context
import android.os.Environment
import android.os.StatFs
import com.recuva.mobile.domain.model.AppSettings
import com.recuva.mobile.domain.model.ScanRecord
import com.recuva.mobile.domain.model.StorageInfo
import com.recuva.mobile.domain.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

/** Tiny on-device store (SharedPreferences) for settings and scan history. Nothing leaves the device. */
class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("recuva_prefs", Context.MODE_PRIVATE)

    fun loadSettings() = AppSettings(
        themeMode = runCatching { ThemeMode.valueOf(prefs.getString("theme", "DARK")!!) }.getOrDefault(ThemeMode.DARK),
        scanFolders = prefs.getBoolean("scan_folders", true),
        scanRoot = prefs.getBoolean("scan_root", false),
        onboarded = prefs.getBoolean("onboarded", false)
    )

    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putString("theme", s.themeMode.name)
            .putBoolean("scan_folders", s.scanFolders)
            .putBoolean("scan_root", s.scanRoot)
            .putBoolean("onboarded", s.onboarded)
            .apply()
    }

    fun loadHistory(): List<ScanRecord> = try {
        val arr = JSONArray(prefs.getString("history", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val c = o.getJSONObject("c")
            ScanRecord(
                timestampMs = o.getLong("t"), durationMs = o.getLong("d"), total = o.getInt("n"),
                perCategory = c.keys().asSequence().associateWith { c.getInt(it) },
                cancelled = o.getBoolean("x")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun saveHistory(list: List<ScanRecord>) {
        val arr = JSONArray()
        list.take(30).forEach { r ->
            arr.put(JSONObject().apply {
                put("t", r.timestampMs); put("d", r.durationMs); put("n", r.total); put("x", r.cancelled)
                put("c", JSONObject().also { c -> r.perCategory.forEach { (k, v) -> c.put(k, v) } })
            })
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    fun clearHistory() = prefs.edit().remove("history").apply()
}

object StorageReader {
    @Suppress("DEPRECATION")
    fun read(): StorageInfo = try {
        val st = StatFs(Environment.getExternalStorageDirectory().path)
        StorageInfo(st.totalBytes, st.availableBytes)
    } catch (e: Exception) {
        StorageInfo(0, 0)
    }
}
