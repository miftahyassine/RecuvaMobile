package com.recuva.mobile

import com.recuva.mobile.domain.usecase.MagicBytes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MagicBytesTest {
    private fun b(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    @Test fun jpeg_matches() = assertEquals(true, MagicBytes.matches("jpg", b(0xFF, 0xD8, 0xFF, 0xE0)))
    @Test fun jpeg_mismatch() = assertEquals(false, MagicBytes.matches("jpg", b(0x89, 0x50, 0x4E, 0x47)))
    @Test fun png_matches() = assertTrue(MagicBytes.matches("png", b(0x89, 0x50, 0x4E, 0x47, 0x0D))!!)
    @Test fun pdf_matches() = assertTrue(MagicBytes.matches("pdf", "%PDF-1.7".toByteArray())!!)
    @Test fun mp4_ftyp_at_offset_4() = assertTrue(MagicBytes.matches("mp4", byteArrayOf(0, 0, 0, 0x18) + "ftypisom".toByteArray())!!)
    @Test fun webp_needs_both_markers() {
        assertTrue(MagicBytes.matches("webp", "RIFF".toByteArray() + byteArrayOf(1, 2, 3, 4) + "WEBP".toByteArray())!!)
        assertFalse(MagicBytes.matches("webp", "RIFF".toByteArray() + byteArrayOf(1, 2, 3, 4) + "WAVE".toByteArray())!!)
    }
    @Test fun short_header_does_not_crash() = assertEquals(false, MagicBytes.matches("png", b(0x89)))
    @Test fun unknown_extension_returns_null() = assertNull(MagicBytes.matches("xyz", b(1, 2, 3)))
    @Test fun text_with_nul_is_rejected() = assertEquals(false, MagicBytes.matches("txt", b(0x41, 0x00, 0x42)))
}
