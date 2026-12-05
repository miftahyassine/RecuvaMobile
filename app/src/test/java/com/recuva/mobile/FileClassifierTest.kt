package com.recuva.mobile

import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.usecase.FileClassifier
import org.junit.Assert.assertEquals
import org.junit.Test

class FileClassifierTest {
    @Test fun extension_is_lowercased() = assertEquals("jpg", FileClassifier.extensionOf("IMG_001.JPG"))
    @Test fun hidden_file_without_extension() = assertEquals("", FileClassifier.extensionOf(".nomedia"))
    @Test fun trashed_prefix_is_removed() = assertEquals("IMG_1.jpg", FileClassifier.displayNameOf(".trashed-1700000000-IMG_1.jpg"))
    @Test fun normal_name_unchanged() = assertEquals("a.png", FileClassifier.displayNameOf("a.png"))
    @Test fun categories_by_extension() {
        assertEquals(FileCategory.PHOTO, FileClassifier.categoryOf("a.heic", null))
        assertEquals(FileCategory.VIDEO, FileClassifier.categoryOf("a.mkv", null))
        assertEquals(FileCategory.AUDIO, FileClassifier.categoryOf("a.flac", null))
        assertEquals(FileCategory.DOCUMENT, FileClassifier.categoryOf("a.docx", null))
        assertEquals(FileCategory.ARCHIVE, FileClassifier.categoryOf("a.7z", null))
        assertEquals(FileCategory.OTHER, FileClassifier.categoryOf("a.xyz", "application/octet-stream"))
    }
    @Test fun category_falls_back_to_mime() = assertEquals(FileCategory.PHOTO, FileClassifier.categoryOf("noext", "image/png"))
}
