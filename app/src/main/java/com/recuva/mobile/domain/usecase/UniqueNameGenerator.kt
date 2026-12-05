package com.recuva.mobile.domain.usecase

object UniqueNameGenerator {
    private val illegal = Regex("[/\\\\:*?\"<>|\\u0000]")

    fun sanitize(name: String): String = name.replace(illegal, "_").trim().ifEmpty { "recovered_file" }

    /** Returns [name], or "base (n).ext" if the name (case-insensitive) already exists. Never overwrites. */
    fun unique(name: String, existing: Set<String>): String {
        val lower = existing.map { it.lowercase() }.toSet()
        if (name.lowercase() !in lower) return name
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 1
        while (true) {
            val candidate = "$base ($n)$ext"
            if (candidate.lowercase() !in lower) return candidate
            n++
        }
    }
}
