package com.recuva.mobile

import com.recuva.mobile.domain.usecase.Format
import com.recuva.mobile.domain.usecase.UniqueNameGenerator
import org.junit.Assert.assertEquals
import org.junit.Test

class RestoreLogicTest {
    @Test fun free_name_is_kept() = assertEquals("a.jpg", UniqueNameGenerator.unique("a.jpg", setOf("b.jpg")))
    @Test fun existing_name_gets_suffix() = assertEquals("a (1).jpg", UniqueNameGenerator.unique("a.jpg", setOf("a.jpg")))
    @Test fun suffix_increments() = assertEquals("a (2).jpg", UniqueNameGenerator.unique("a.jpg", setOf("a.jpg", "a (1).jpg")))
    @Test fun comparison_is_case_insensitive() = assertEquals("A (1).JPG", UniqueNameGenerator.unique("A.JPG", setOf("a.jpg")))
    @Test fun name_without_extension() = assertEquals("notes (1)", UniqueNameGenerator.unique("notes", setOf("notes")))
    @Test fun illegal_characters_are_replaced() = assertEquals("a_b_c.txt", UniqueNameGenerator.sanitize("a/b:c.txt"))
    @Test fun blank_name_gets_fallback() = assertEquals("recovered_file", UniqueNameGenerator.sanitize("  "))
    @Test fun size_formatting() {
        assertEquals("512 B", Format.size(512))
        assertEquals("1.0 KB", Format.size(1024))
        assertEquals("1.5 MB", Format.size(1572864))
    }
    @Test fun duration_formatting() {
        assertEquals("1:05", Format.duration(65_000))
        assertEquals("1:01:01", Format.duration(3_661_000))
    }
}
