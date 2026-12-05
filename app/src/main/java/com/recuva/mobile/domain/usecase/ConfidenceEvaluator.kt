package com.recuva.mobile.domain.usecase

import com.recuva.mobile.domain.model.Confidence
import com.recuva.mobile.domain.model.RecoverySource

data class Assessment(val confidence: Confidence, val evidence: String)

/** Maps detection evidence to a confidence level. Never returns a level the evidence does not support. */
object ConfidenceEvaluator {
    fun evaluate(source: RecoverySource, sizeBytes: Long, readable: Boolean, signatureMatch: Boolean?): Assessment {
        if (!readable) return Assessment(Confidence.NOT_RECOVERABLE, "Content could not be opened for reading.")
        if (sizeBytes <= 0) return Assessment(Confidence.NOT_RECOVERABLE, "The file is empty (0 bytes).")
        if (signatureMatch == false) {
            return Assessment(Confidence.LOW, "Readable, but the file header does not match its extension; it may be truncated or corrupt.")
        }
        val sig = when (signatureMatch) {
            true -> " File header matches the extension."
            else -> " No header check is available for this type."
        }
        return when (source) {
            RecoverySource.MEDIASTORE_TRASH ->
                Assessment(Confidence.HIGH, "Marked as trashed by Android MediaStore and content is readable.$sig")
            RecoverySource.TRASH_FOLDER ->
                if (signatureMatch == true) Assessment(Confidence.MEDIUM, "Found inside a trash/recycle folder; content is readable.$sig")
                else Assessment(Confidence.LOW, "Found inside a trash/recycle folder; content is readable.$sig")
            RecoverySource.ORPHAN_FRAGMENT ->
                Assessment(Confidence.LOW, "Orphaned fragment from a file-system check (LOST.DIR); may be partial.$sig")
            RecoverySource.ROOT_ACCESS ->
                if (signatureMatch == true) Assessment(Confidence.MEDIUM, "Found via root listing of a trash location; content is readable.$sig")
                else Assessment(Confidence.LOW, "Found via root listing of a trash location; content is readable.$sig")
        }
    }
}
