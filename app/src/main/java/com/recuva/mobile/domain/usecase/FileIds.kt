package com.recuva.mobile.domain.usecase

import com.recuva.mobile.domain.model.RecoverySource

object FileIds {
    /** Stable, URL-safe id derived from source + uri. */
    fun make(source: RecoverySource, uri: String): String =
        (("${source.name}|$uri").hashCode().toLong() and 0xFFFFFFFFL).toString()
}
