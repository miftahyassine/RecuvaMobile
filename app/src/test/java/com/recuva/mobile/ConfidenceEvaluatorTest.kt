package com.recuva.mobile

import com.recuva.mobile.domain.model.Confidence
import com.recuva.mobile.domain.model.RecoverySource
import com.recuva.mobile.domain.usecase.ConfidenceEvaluator
import org.junit.Assert.assertEquals
import org.junit.Test

class ConfidenceEvaluatorTest {
    private fun c(s: RecoverySource, size: Long, readable: Boolean, sig: Boolean?) =
        ConfidenceEvaluator.evaluate(s, size, readable, sig).confidence

    @Test fun unreadable_is_not_recoverable() = assertEquals(Confidence.NOT_RECOVERABLE, c(RecoverySource.MEDIASTORE_TRASH, 100, false, true))
    @Test fun empty_is_not_recoverable() = assertEquals(Confidence.NOT_RECOVERABLE, c(RecoverySource.TRASH_FOLDER, 0, true, true))
    @Test fun mediastore_readable_is_high() = assertEquals(Confidence.HIGH, c(RecoverySource.MEDIASTORE_TRASH, 100, true, true))
    @Test fun mediastore_with_header_mismatch_is_low() = assertEquals(Confidence.LOW, c(RecoverySource.MEDIASTORE_TRASH, 100, true, false))
    @Test fun folder_with_signature_is_medium() = assertEquals(Confidence.MEDIUM, c(RecoverySource.TRASH_FOLDER, 100, true, true))
    @Test fun folder_without_signature_is_low() = assertEquals(Confidence.LOW, c(RecoverySource.TRASH_FOLDER, 100, true, null))
    @Test fun orphan_is_never_above_low() = assertEquals(Confidence.LOW, c(RecoverySource.ORPHAN_FRAGMENT, 100, true, true))
    @Test fun root_with_signature_is_medium() = assertEquals(Confidence.MEDIUM, c(RecoverySource.ROOT_ACCESS, 100, true, true))
}
